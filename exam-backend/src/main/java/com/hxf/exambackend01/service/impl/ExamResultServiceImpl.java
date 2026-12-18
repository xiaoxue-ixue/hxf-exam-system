package com.hxf.exambackend01.service.impl;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.hxf.exambackend01.common.BusinessException;
import com.hxf.exambackend01.common.ExamRule;
import com.hxf.exambackend01.common.QuestionDict;
import com.hxf.exambackend01.dto.AnswerItemDTO;
import com.hxf.exambackend01.dto.ExamSubmitDTO;
import com.hxf.exambackend01.dto.GradeDTO;
import com.hxf.exambackend01.dto.GradeItemDTO;
import com.hxf.exambackend01.entity.AnswerRecord;
import com.hxf.exambackend01.entity.Exam;
import com.hxf.exambackend01.entity.ExamResult;
import com.hxf.exambackend01.entity.ExamStudent;
import com.hxf.exambackend01.entity.Paper;
import com.hxf.exambackend01.entity.PaperQuestion;
import com.hxf.exambackend01.entity.Question;
import com.hxf.exambackend01.entity.SysUser;
import com.hxf.exambackend01.mapper.AnswerRecordMapper;
import com.hxf.exambackend01.mapper.ExamMapper;
import com.hxf.exambackend01.mapper.ExamResultMapper;
import com.hxf.exambackend01.mapper.ExamStudentMapper;
import com.hxf.exambackend01.mapper.PaperMapper;
import com.hxf.exambackend01.mapper.PaperQuestionMapper;
import com.hxf.exambackend01.mapper.QuestionMapper;
import com.hxf.exambackend01.mapper.SysUserMapper;
import com.hxf.exambackend01.service.ExamResultService;
import com.hxf.exambackend01.util.SecurityUtil;
import com.hxf.exambackend01.vo.AnswerDetailVO;
import com.hxf.exambackend01.vo.ExamResultExcelDTO;
import com.hxf.exambackend01.vo.ExamStatisticsVO;
import com.hxf.exambackend01.vo.MyResultVO;
import com.hxf.exambackend01.vo.ScoreSegmentVO;
import com.hxf.exambackend01.vo.StudentResultVO;
import com.hxf.exambackend01.vo.WrongQuestionVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 交卷判分与成绩服务实现。
 *
 * <p>判分口径（需求 F-67）：单选、多选、判断由系统自动判分（1~3），
 * 填空（4）与简答（5）算主观题，交卷后得分留空，等教师阅卷。
 * 只要卷子里有填空或简答，交卷后状态就是"待阅卷"。</p>
 */
@Service
public class ExamResultServiceImpl implements ExamResultService {

    // 题型名称与「是否客观题」统一在 QuestionDict（第 15 周收口）
    /** 自动交卷宽限（秒）：倒计时归零后的请求可能还在路上 */
    private static final long SUBMIT_GRACE_SECONDS = 60;

    private final ExamMapper examMapper;
    private final ExamStudentMapper examStudentMapper;
    private final ExamResultMapper examResultMapper;
    private final AnswerRecordMapper answerRecordMapper;
    private final PaperMapper paperMapper;
    private final PaperQuestionMapper paperQuestionMapper;
    private final QuestionMapper questionMapper;
    private final SysUserMapper sysUserMapper;

    public ExamResultServiceImpl(ExamMapper examMapper,
                                 ExamStudentMapper examStudentMapper,
                                 ExamResultMapper examResultMapper,
                                 AnswerRecordMapper answerRecordMapper,
                                 PaperMapper paperMapper,
                                 PaperQuestionMapper paperQuestionMapper,
                                 QuestionMapper questionMapper,
                                 SysUserMapper sysUserMapper) {
        this.examMapper = examMapper;
        this.examStudentMapper = examStudentMapper;
        this.examResultMapper = examResultMapper;
        this.answerRecordMapper = answerRecordMapper;
        this.paperMapper = paperMapper;
        this.paperQuestionMapper = paperQuestionMapper;
        this.questionMapper = questionMapper;
        this.sysUserMapper = sysUserMapper;
    }

    // ================= 学生：交卷 =================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submit(Long examId, ExamSubmitDTO dto) {
        Long studentId = getCurrentUserId();
        if (studentId == null) {
            throw new BusinessException("登录已失效，请重新登录");
        }
        Exam exam = getExamOrThrow(examId);
        if (exam.getStatus() == null || exam.getStatus() != 1) {
            throw new BusinessException("考试尚未发布");
        }
        List<ExamStudent> relations = examStudentMapper.selectList(new LambdaQueryWrapper<ExamStudent>()
                .eq(ExamStudent::getExamId, examId)
                .eq(ExamStudent::getStudentId, studentId));
        if (relations.isEmpty()) {
            throw new BusinessException("你没有被分配到这场考试");
        }
        ExamStudent relation = relations.get(0);
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(exam.getStartTime())) {
            throw new BusinessException("考试尚未开始");
        }
        // 没有开考记录就不许交卷：否则直接调交卷接口就能占掉唯一键、绕过答题流程
        if (relation.getStartTime() == null) {
            throw new BusinessException("请先进入考试再交卷");
        }
        Long submitted = examResultMapper.selectCount(new LambdaQueryWrapper<ExamResult>()
                .eq(ExamResult::getExamId, examId)
                .eq(ExamResult::getStudentId, studentId));
        if (submitted != null && submitted > 0) {
            throw new BusinessException("你已交卷，不能重复提交");
        }
        // 超时判断也按个人截止时刻：考满个人时长或考场窗口先关，都算结束；
        // 额外放行 60 秒，给倒计时归零那一刻发出的自动交卷请求留出在路上的时间
        LocalDateTime deadline = calcDeadline(exam, relation.getStartTime());
        if (now.isAfter(deadline.plusSeconds(SUBMIT_GRACE_SECONDS))) {
            throw new BusinessException("考试已结束，无法交卷");
        }

        List<PaperQuestion> paperQuestions = listPaperQuestions(exam.getPaperId());
        if (paperQuestions.isEmpty()) {
            throw new BusinessException("试卷没有题目，请联系教师");
        }
        Map<Long, Question> questionMap = getQuestionMap(paperQuestions);
        Map<Long, String> answerMap = new HashMap<>();
        if (dto != null && dto.getAnswers() != null) {
            for (AnswerItemDTO item : dto.getAnswers()) {
                if (item != null && item.getQuestionId() != null) {
                    answerMap.put(item.getQuestionId(), item.getUserAnswer());
                }
            }
        }

        int objectiveScore = 0;
        boolean hasSubjective = false;
        List<AnswerRecord> records = new ArrayList<>();
        for (PaperQuestion paperQuestion : paperQuestions) {
            Question question = questionMap.get(paperQuestion.getQuestionId());
            if (question == null) {
                continue;
            }
            Integer type = question.getType();
            String userAnswer = answerMap.get(question.getId());
            if (userAnswer != null) {
                userAnswer = userAnswer.trim();
                if (userAnswer.isEmpty()) {
                    userAnswer = null;
                }
            }
            AnswerRecord record = new AnswerRecord();
            record.setExamId(examId);
            record.setStudentId(studentId);
            record.setQuestionId(question.getId());
            record.setUserAnswer(userAnswer);

            if (QuestionDict.isObjective(type)) {
                boolean correct = isCorrect(type, userAnswer, question.getAnswer());
                record.setIsCorrect(correct ? 1 : 0);
                record.setScore(correct ? nvl(paperQuestion.getScore()) : 0);
                objectiveScore += record.getScore();
            } else {
                // 主观题：得分留空，等教师阅卷
                record.setIsCorrect(null);
                record.setScore(null);
                hasSubjective = true;
            }
            records.add(record);
        }

        for (AnswerRecord record : records) {
            answerRecordMapper.insert(record);
        }

        ExamResult result = new ExamResult();
        result.setExamId(examId);
        result.setStudentId(studentId);
        result.setObjectiveScore(objectiveScore);
        result.setSubjectiveScore(0);
        result.setTotalScore(objectiveScore);
        // 有主观题就是"待阅卷"，全客观题当场完成
        result.setStatus(hasSubjective ? 0 : 1);
        result.setSubmitTime(now);
        try {
            examResultMapper.insert(result);
        } catch (DuplicateKeyException e) {
            // 唯一键 uk_exam_student 兜底：并发双击也只成功一次
            throw new BusinessException("你已交卷，不能重复提交");
        }
        // 切屏次数随答卷一起上报（第 14 周新增）。放在这里写：
        // 前面的校验已经保证了「这次交卷是有效的、唯一的」，覆盖式写入不会丢数据。
        // 空值按 0 处理；负数按 0 处理，避免前端脏数据落库。
        int switchCount = dto == null || dto.getSwitchCount() == null
                ? 0 : Math.max(0, dto.getSwitchCount());
        examStudentMapper.update(null, new LambdaUpdateWrapper<ExamStudent>()
                .eq(ExamStudent::getExamId, examId)
                .eq(ExamStudent::getStudentId, studentId)
                .set(ExamStudent::getSwitchCount, switchCount));
    }

    // ================= 学生：成绩与明细 =================

    @Override
    public MyResultVO myResult(Long examId) {
        Long studentId = getCurrentUserId();
        Exam exam = getExamOrThrow(examId);
        ExamResult result = getResultOrThrow(examId, studentId);
        ensureExamEnded(exam);

        MyResultVO vo = new MyResultVO();
        vo.setExamId(examId);
        vo.setExamName(exam.getName());
        Paper paper = paperMapper.selectById(exam.getPaperId());
        vo.setPaperScore(paper != null ? paper.getTotalScore() : null);
        vo.setPassScore(exam.getPassScore());
        vo.setObjectiveScore(result.getObjectiveScore());
        vo.setSubjectiveScore(result.getSubjectiveScore());
        vo.setTotalScore(result.getTotalScore());
        vo.setStatus(result.getStatus());
        vo.setStatusName(result.getStatus() != null && result.getStatus() == 1 ? "已完成" : "待阅卷");
        vo.setSubmitTime(result.getSubmitTime());
        vo.setIsPass(result.getStatus() != null && result.getStatus() == 1
                ? nvl(result.getTotalScore()) >= nvl(exam.getPassScore()) : null);
        return vo;
    }

    @Override
    public List<AnswerDetailVO> myDetail(Long examId) {
        Long studentId = getCurrentUserId();
        Exam exam = getExamOrThrow(examId);
        getResultOrThrow(examId, studentId);
        ensureExamEnded(exam);
        return buildDetails(exam, studentId);
    }

    // ================= 教师：成绩、明细、阅卷 =================

    @Override
    public List<StudentResultVO> results(Long examId) {
        Exam exam = getExamOrThrow(examId);
        Paper paper = paperMapper.selectById(exam.getPaperId());
        Integer paperScore = paper != null ? paper.getTotalScore() : null;
        List<ExamResult> results = examResultMapper.selectList(new LambdaQueryWrapper<ExamResult>()
                .eq(ExamResult::getExamId, examId)
                .orderByDesc(ExamResult::getTotalScore));
        if (results.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> studentIds = results.stream().map(ExamResult::getStudentId).collect(Collectors.toList());
        Map<Long, SysUser> userMap = sysUserMapper.selectBatchIds(studentIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));
        // 一次查出全场答卷，按学生分组，避免逐人查库
        Map<Long, List<AnswerRecord>> recordMap = answerRecordMapper.selectList(
                        new LambdaQueryWrapper<AnswerRecord>().eq(AnswerRecord::getExamId, examId))
                .stream().collect(Collectors.groupingBy(AnswerRecord::getStudentId));
        // 一次查出全场考生的切屏次数，避免逐人查库（第 14 周新增）
        Map<Long, Integer> switchCountMap = getSwitchCountMap(examId);

        List<StudentResultVO> list = new ArrayList<>();
        for (ExamResult result : results) {
            SysUser user = userMap.get(result.getStudentId());
            StudentResultVO vo = new StudentResultVO();
            vo.setStudentId(result.getStudentId());
            vo.setUsername(user != null ? user.getUsername() : "");
            vo.setRealName(user != null ? user.getRealName() : "");
            vo.setObjectiveScore(result.getObjectiveScore());
            vo.setSubjectiveScore(result.getSubjectiveScore());
            vo.setTotalScore(result.getTotalScore());
            vo.setPassScore(exam.getPassScore());
            vo.setPaperScore(paperScore);
            vo.setStatus(result.getStatus());
            vo.setStatusName(result.getStatus() != null && result.getStatus() == 1 ? "已完成" : "待阅卷");
            vo.setSubmitTime(result.getSubmitTime());
            vo.setPendingCount(countPending(recordMap.get(result.getStudentId())));
            vo.setIsPass(result.getStatus() != null && result.getStatus() == 1
                    ? nvl(result.getTotalScore()) >= nvl(exam.getPassScore()) : null);
            // 切屏次数原样带出；是否违规现算不落库，规则只有 ExamRule 一处（第 14 周新增）
            Integer switchCount = switchCountMap.get(result.getStudentId());
            vo.setSwitchCount(switchCount);
            vo.setSwitchViolation(ExamRule.isSwitchViolation(switchCount));
            list.add(vo);
        }
        return list;
    }

    @Override
    public List<AnswerDetailVO> answerDetail(Long examId, Long studentId) {
        Exam exam = getExamOrThrow(examId);
        getResultOrThrow(examId, studentId);
        return buildDetails(exam, studentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void grade(Long examId, Long studentId, GradeDTO dto) {
        Exam exam = getExamOrThrow(examId);
        ExamResult result = getResultOrThrow(examId, studentId);
        if (dto == null || dto.getItems() == null || dto.getItems().isEmpty()) {
            throw new BusinessException("请至少给一道主观题打分");
        }
        List<PaperQuestion> relations = listPaperQuestions(exam.getPaperId());
        Map<Long, PaperQuestion> relationMap = relations.stream()
                .collect(Collectors.toMap(PaperQuestion::getQuestionId, Function.identity(), (a, b) -> a));
        Map<Long, Question> questionMap = getQuestionMap(relations);

        // 先全部校验、再动库：避免一半写入、一半失败
        for (GradeItemDTO item : dto.getItems()) {
            if (item == null || item.getQuestionId() == null) {
                throw new BusinessException("题目 ID 不能为空");
            }
            PaperQuestion relation = relationMap.get(item.getQuestionId());
            Question question = questionMap.get(item.getQuestionId());
            if (relation == null || question == null) {
                throw new BusinessException("题目不属于这张试卷：ID " + item.getQuestionId());
            }
            if (QuestionDict.isObjective(question.getType())) {
                throw new BusinessException("客观题由系统自动判分，不能手工给分");
            }
            if (item.getScore() == null) {
                throw new BusinessException("请填写得分");
            }
            if (item.getScore() < 0 || item.getScore() > nvl(relation.getScore())) {
                throw new BusinessException("给分必须在 0 ~ " + relation.getScore() + " 之间");
            }
        }

        for (GradeItemDTO item : dto.getItems()) {
            AnswerRecord record = answerRecordMapper.selectOne(new LambdaQueryWrapper<AnswerRecord>()
                    .eq(AnswerRecord::getExamId, examId)
                    .eq(AnswerRecord::getStudentId, studentId)
                    .eq(AnswerRecord::getQuestionId, item.getQuestionId())
                    .last("limit 1"));
            if (record == null) {
                throw new BusinessException("找不到该题的答卷记录");
            }
            record.setScore(item.getScore());
            answerRecordMapper.updateById(record);
        }

        // 重新汇总主观题得分与待阅题数
        List<AnswerRecord> records = answerRecordMapper.selectList(new LambdaQueryWrapper<AnswerRecord>()
                .eq(AnswerRecord::getExamId, examId)
                .eq(AnswerRecord::getStudentId, studentId));
        int subjectiveScore = 0;
        int pending = 0;
        for (AnswerRecord record : records) {
            Question question = questionMap.get(record.getQuestionId());
            if (question == null || QuestionDict.isObjective(question.getType())) {
                continue;
            }
            if (record.getScore() == null) {
                pending++;
            } else {
                subjectiveScore += record.getScore();
            }
        }
        result.setSubjectiveScore(subjectiveScore);
        result.setTotalScore(nvl(result.getObjectiveScore()) + subjectiveScore);
        result.setStatus(pending == 0 ? 1 : 0);
        examResultMapper.updateById(result);
    }

    // ================= 统计与导出 =================

    @Override
    public ExamStatisticsVO statistics(Long examId) {
        Exam exam = getExamOrThrow(examId);
        Paper paper = paperMapper.selectById(exam.getPaperId());
        int paperScore = paper != null && paper.getTotalScore() != null ? paper.getTotalScore() : 100;

        List<ExamResult> results = examResultMapper.selectList(new LambdaQueryWrapper<ExamResult>()
                .eq(ExamResult::getExamId, examId));
        ExamStatisticsVO vo = new ExamStatisticsVO();
        Long assigned = examStudentMapper.selectCount(new LambdaQueryWrapper<ExamStudent>()
                .eq(ExamStudent::getExamId, examId));
        vo.setAssignedCount(assigned != null ? assigned.intValue() : 0);
        vo.setSubmittedCount(results.size());
        vo.setPaperScore(paperScore);
        vo.setPendingCount((int) results.stream()
                .filter(r -> r.getStatus() == null || r.getStatus() == 0).count());

        if (results.isEmpty()) {
            vo.setAvgScore(0.0);
            vo.setMaxScore(0);
            vo.setMinScore(0);
            vo.setPassCount(0);
            vo.setPassRate(0.0);
            vo.setSegments(emptySegments());
            vo.setWrongQuestions(Collections.emptyList());
            return vo;
        }

        int sum = 0;
        int max = Integer.MIN_VALUE;
        int min = Integer.MAX_VALUE;
        int passCount = 0;
        for (ExamResult result : results) {
            int score = nvl(result.getTotalScore());
            sum += score;
            max = Math.max(max, score);
            min = Math.min(min, score);
            if (result.getStatus() != null && result.getStatus() == 1 && score >= nvl(exam.getPassScore())) {
                passCount++;
            }
        }
        vo.setAvgScore(round1(sum * 1.0 / results.size()));
        vo.setMaxScore(max);
        vo.setMinScore(min);
        vo.setPassCount(passCount);
        vo.setPassRate(round1(passCount * 100.0 / results.size()));

        // 分数段按试卷总分百分比划分：40 分卷也能直接出图
        int[] counts = new int[5];
        for (ExamResult result : results) {
            double percent = nvl(result.getTotalScore()) * 100.0 / paperScore;
            counts[segmentIndex(percent)]++;
        }
        List<ScoreSegmentVO> segments = new ArrayList<>();
        String[] labels = {"0%~59%", "60%~69%", "70%~79%", "80%~89%", "90%~100%"};
        for (int i = 0; i < labels.length; i++) {
            segments.add(new ScoreSegmentVO(labels[i], counts[i]));
        }
        vo.setSegments(segments);
        vo.setWrongQuestions(buildWrongQuestions(exam, results.size()));
        return vo;
    }

    @Override
    public void export(Long examId, OutputStream out) {
        Exam exam = getExamOrThrow(examId);
        List<StudentResultVO> results = results(examId);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        List<ExamResultExcelDTO> rows = new ArrayList<>();
        for (StudentResultVO r : results) {
            ExamResultExcelDTO row = new ExamResultExcelDTO();
            row.setUsername(r.getUsername());
            row.setRealName(r.getRealName());
            row.setObjectiveScore(r.getObjectiveScore());
            row.setSubjectiveScore(r.getSubjectiveScore());
            row.setTotalScore(r.getTotalScore());
            row.setPassScore(r.getPassScore());
            row.setPassText(r.getIsPass() == null ? "待阅卷" : (r.getIsPass() ? "及格" : "不及格"));
            row.setStatusName(r.getStatusName());
            row.setSwitchCount(r.getSwitchCount());
            // 没上报过写「—」，不要写成「否」——「没数据」和「没违规」是两回事
            row.setSwitchViolationText(r.getSwitchCount() == null ? "—"
                    : (Boolean.TRUE.equals(r.getSwitchViolation()) ? "是" : "否"));
            row.setSubmitTime(r.getSubmitTime() != null ? r.getSubmitTime().format(fmt) : "");
            rows.add(row);
        }
        EasyExcel.write(out, ExamResultExcelDTO.class).sheet(exam.getName() + "-成绩单").doWrite(rows);
    }

    // ================= 私有工具 =================

    private Exam getExamOrThrow(Long examId) {
        Exam exam = examMapper.selectById(examId);
        if (exam == null) {
            throw new BusinessException("考试不存在");
        }
        return exam;
    }

    private ExamResult getResultOrThrow(Long examId, Long studentId) {
        ExamResult result = examResultMapper.selectOne(new LambdaQueryWrapper<ExamResult>()
                .eq(ExamResult::getExamId, examId)
                .eq(ExamResult::getStudentId, studentId)
                .last("limit 1"));
        if (result == null) {
            throw new BusinessException("该考生还没有交卷");
        }
        return result;
    }

    private void ensureExamEnded(Exam exam) {
        if (LocalDateTime.now().isBefore(exam.getEndTime())) {
            throw new BusinessException("考试尚未结束，暂时不能查看成绩与解析");
        }
    }

    /** 个人交卷截止时刻 = min(考试结束时间, 开考时间 + 考试时长) */
    private LocalDateTime calcDeadline(Exam exam, LocalDateTime startTime) {
        LocalDateTime personal = startTime.plusMinutes(exam.getDuration());
        return personal.isBefore(exam.getEndTime()) ? personal : exam.getEndTime();
    }

    private List<PaperQuestion> listPaperQuestions(Long paperId) {
        return paperQuestionMapper.selectList(new LambdaQueryWrapper<PaperQuestion>()
                .eq(PaperQuestion::getPaperId, paperId)
                .orderByAsc(PaperQuestion::getSeq));
    }

    private Map<Long, Question> getQuestionMap(List<PaperQuestion> relations) {
        if (relations.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> ids = relations.stream().map(PaperQuestion::getQuestionId).collect(Collectors.toList());
        return questionMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Question::getId, Function.identity(), (a, b) -> a));
    }

    /** 逐题明细：教师与学生共用，是否可见参考答案由调用方校验 */
    private List<AnswerDetailVO> buildDetails(Exam exam, Long studentId) {
        List<PaperQuestion> relations = listPaperQuestions(exam.getPaperId());
        Map<Long, Question> questionMap = getQuestionMap(relations);
        Map<Long, AnswerRecord> recordMap = answerRecordMapper.selectList(new LambdaQueryWrapper<AnswerRecord>()
                        .eq(AnswerRecord::getExamId, exam.getId())
                        .eq(AnswerRecord::getStudentId, studentId))
                .stream().collect(Collectors.toMap(AnswerRecord::getQuestionId, Function.identity(), (a, b) -> a));

        List<AnswerDetailVO> list = new ArrayList<>();
        for (PaperQuestion relation : relations) {
            Question question = questionMap.get(relation.getQuestionId());
            if (question == null) {
                continue;
            }
            AnswerRecord record = recordMap.get(question.getId());
            AnswerDetailVO vo = new AnswerDetailVO();
            vo.setQuestionId(question.getId());
            vo.setSeq(relation.getSeq());
            vo.setType(question.getType());
            vo.setTypeName(QuestionDict.typeName(question.getType()));
            vo.setStem(question.getContent());
            vo.setOptions(question.getOptions());
            vo.setStudentAnswer(record != null ? record.getUserAnswer() : null);
            vo.setCorrectAnswer(question.getAnswer());
            vo.setAnalysis(question.getAnalysis());
            vo.setMaxScore(relation.getScore());
            vo.setScore(record != null ? record.getScore() : null);
            vo.setIsCorrect(record != null ? record.getIsCorrect() : null);
            vo.setObjective(QuestionDict.isObjective(question.getType()));
            list.add(vo);
        }
        return list;
    }

    private List<WrongQuestionVO> buildWrongQuestions(Exam exam, int submittedCount) {
        if (submittedCount == 0) {
            return Collections.emptyList();
        }
        List<PaperQuestion> relations = listPaperQuestions(exam.getPaperId());
        Map<Long, Question> questionMap = getQuestionMap(relations);
        Map<Long, Integer> wrongMap = new HashMap<>();
        List<AnswerRecord> records = answerRecordMapper.selectList(new LambdaQueryWrapper<AnswerRecord>()
                .eq(AnswerRecord::getExamId, exam.getId()));
        for (AnswerRecord record : records) {
            if (record.getIsCorrect() != null && record.getIsCorrect() == 0) {
                wrongMap.merge(record.getQuestionId(), 1, Integer::sum);
            }
        }
        List<WrongQuestionVO> list = new ArrayList<>();
        for (PaperQuestion relation : relations) {
            Question question = questionMap.get(relation.getQuestionId());
            if (question == null || !QuestionDict.isObjective(question.getType())) {
                continue;
            }
            int wrong = wrongMap.getOrDefault(question.getId(), 0);
            if (wrong == 0) {
                continue;
            }
            WrongQuestionVO vo = new WrongQuestionVO();
            vo.setQuestionId(question.getId());
            vo.setSeq(relation.getSeq());
            vo.setType(question.getType());
            vo.setTypeName(QuestionDict.typeName(question.getType()));
            vo.setStem(question.getContent());
            vo.setWrongCount(wrong);
            vo.setTotalCount(submittedCount);
            vo.setAccuracy(round1((submittedCount - wrong) * 100.0 / submittedCount));
            list.add(vo);
        }
        list.sort((a, b) -> b.getWrongCount() - a.getWrongCount());
        return list;
    }

    private int countPending(List<AnswerRecord> records) {
        if (records == null) {
            return 0;
        }
        return (int) records.stream().filter(r -> r.getScore() == null).count();
    }

    /**
     * 各考生的切屏次数（第 14 周新增）：从 exam_student 批量取。
     *
     * <p>只把有值的记录放进 Map。成绩列表里出现 null 的唯一原因是
     * 这份卷子是在引入上报之前交的；缺考的考生不进成绩列表。</p>
     */
    private Map<Long, Integer> getSwitchCountMap(Long examId) {
        Map<Long, Integer> map = new HashMap<>();
        List<ExamStudent> relations = examStudentMapper.selectList(
                new LambdaQueryWrapper<ExamStudent>().eq(ExamStudent::getExamId, examId));
        for (ExamStudent relation : relations) {
            if (relation.getSwitchCount() != null) {
                map.put(relation.getStudentId(), relation.getSwitchCount());
            }
        }
        return map;
    }

    /**
     * 客观题判分（单选、多选、判断）。
     * 单选/判断忽略大小写直接比较；多选按集合比较（顺序无关）。
     * 包级可见：让单元测试能直接断言判分规则，不必启动数据库。
     */
    static boolean isCorrect(Integer type, String userAnswer, String correctAnswer) {
        if (userAnswer == null || correctAnswer == null) {
            return false;
        }
        String user = normalize(userAnswer);
        String correct = normalize(correctAnswer);
        if (user.isEmpty() || correct.isEmpty()) {
            return false;
        }
        if (type == 2) {
            return splitSort(user).equals(splitSort(correct));
        }
        return user.equalsIgnoreCase(correct);
    }

    static String normalize(String answer) {
        return answer == null ? "" : answer.replace('，', ',').replaceAll("\\s+", "").trim();
    }

    static String splitSort(String answer) {
        String[] parts = answer.split(",");
        List<String> list = new ArrayList<>();
        for (String part : parts) {
            if (!part.isEmpty()) {
                list.add(part.trim().toUpperCase());
            }
        }
        Collections.sort(list);
        return String.join(",", list);
    }

    private int segmentIndex(double percent) {
        if (percent < 60) return 0;
        if (percent < 70) return 1;
        if (percent < 80) return 2;
        if (percent < 90) return 3;
        return 4;
    }

    private List<ScoreSegmentVO> emptySegments() {
        String[] labels = {"0%~59%", "60%~69%", "70%~79%", "80%~89%", "90%~100%"};
        List<ScoreSegmentVO> list = new ArrayList<>();
        for (String label : labels) {
            list.add(new ScoreSegmentVO(label, 0));
        }
        return list;
    }

    private double round1(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    private int nvl(Integer value) {
        return value == null ? 0 : value;
    }

    /** 从 SecurityUtil 取当前登录用户名，再查库拿 userId */
    private Long getCurrentUserId() {
        String username = SecurityUtil.currentUsername();
        if (username == null) {
            return null;
        }
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        return user != null ? user.getId() : null;
    }
}
