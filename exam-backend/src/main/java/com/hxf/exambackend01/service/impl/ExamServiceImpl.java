package com.hxf.exambackend01.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hxf.exambackend01.common.BusinessException;
import com.hxf.exambackend01.dto.ExamQueryDTO;
import com.hxf.exambackend01.dto.ExamSaveDTO;
import com.hxf.exambackend01.dto.ExamStudentDTO;
import com.hxf.exambackend01.entity.Exam;
import com.hxf.exambackend01.entity.ExamResult;
import com.hxf.exambackend01.entity.ExamStudent;
import com.hxf.exambackend01.entity.Paper;
import com.hxf.exambackend01.entity.PaperQuestion;
import com.hxf.exambackend01.entity.Question;
import com.hxf.exambackend01.entity.SysUser;
import com.hxf.exambackend01.entity.SysUserRole;
import com.hxf.exambackend01.mapper.ExamMapper;
import com.hxf.exambackend01.mapper.ExamResultMapper;
import com.hxf.exambackend01.mapper.ExamStudentMapper;
import com.hxf.exambackend01.mapper.PaperMapper;
import com.hxf.exambackend01.mapper.PaperQuestionMapper;
import com.hxf.exambackend01.mapper.QuestionMapper;
import com.hxf.exambackend01.mapper.SysUserMapper;
import com.hxf.exambackend01.mapper.SysUserRoleMapper;
import com.hxf.exambackend01.service.ExamService;
import com.hxf.exambackend01.vo.ExamPaperVO;
import com.hxf.exambackend01.vo.ExamQuestionVO;
import com.hxf.exambackend01.vo.ExamStudentVO;
import com.hxf.exambackend01.vo.ExamVO;
import com.hxf.exambackend01.vo.MyExamVO;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 考试服务实现：状态机（4 状态 / 2 存储值）+ 发布撤销 + 考生分配。
 */
@Service
public class ExamServiceImpl implements ExamService {

    /** 学生角色 ID：与 schema.sql 里 sys_role 的初始化数据对应（魔法数字，已记入缺口 G3） */
    private static final long STUDENT_ROLE_ID = 3L;

    private final ExamMapper examMapper;
    private final ExamStudentMapper examStudentMapper;
    private final ExamResultMapper examResultMapper;
    private final PaperMapper paperMapper;
    private final QuestionMapper questionMapper;
    private final PaperQuestionMapper paperQuestionMapper;
    private final SysUserMapper sysUserMapper;
    private final SysUserRoleMapper sysUserRoleMapper;

    public ExamServiceImpl(ExamMapper examMapper,
                           ExamStudentMapper examStudentMapper,
                           ExamResultMapper examResultMapper,
                           PaperMapper paperMapper,
                           QuestionMapper questionMapper,
                           PaperQuestionMapper paperQuestionMapper,
                           SysUserMapper sysUserMapper,
                           SysUserRoleMapper sysUserRoleMapper) {
        this.examMapper = examMapper;
        this.examStudentMapper = examStudentMapper;
        this.examResultMapper = examResultMapper;
        this.paperMapper = paperMapper;
        this.questionMapper = questionMapper;
        this.paperQuestionMapper = paperQuestionMapper;
        this.sysUserMapper = sysUserMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
    }

    // ================= 查询 =================

    @Override
    public Page<ExamVO> page(ExamQueryDTO query) {
        Page<Exam> page = new Page<>(query.getPageNum(), query.getPageSize());
        LambdaQueryWrapper<Exam> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(query.getKeyword()), Exam::getName, query.getKeyword())
                .orderByDesc(Exam::getId);
        Page<Exam> ePage = examMapper.selectPage(page, wrapper);

        // 三个 Map 消 N+1：试卷名、创建人名、考生数各一次查询
        Map<Long, String> paperNameMap = getPaperNameMap();
        Map<Long, String> userNameMap = getUserNameMap();
        Map<Long, Long> studentCountMap = getStudentCountMap();

        Page<ExamVO> voPage = new Page<>(ePage.getCurrent(), ePage.getSize(), ePage.getTotal());
        voPage.setRecords(ePage.getRecords().stream()
                .map(e -> toVO(e, paperNameMap, userNameMap, studentCountMap))
                .collect(Collectors.toList()));
        return voPage;
    }

    @Override
    public ExamVO detail(Long id) {
        Exam exam = examMapper.selectById(id);
        if (exam == null) {
            throw new BusinessException("考试不存在");
        }
        return toVO(exam, getPaperNameMap(), getUserNameMap(), getStudentCountMap());
    }

    // ================= 写操作 =================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(ExamSaveDTO dto) {
        validate(dto);
        Exam exam = new Exam();
        exam.setName(dto.getName().trim());
        exam.setPaperId(dto.getPaperId());
        exam.setStartTime(dto.getStartTime());
        exam.setEndTime(dto.getEndTime());
        exam.setDuration(dto.getDuration() != null ? dto.getDuration() : 60);
        exam.setPassScore(dto.getPassScore() != null ? dto.getPassScore() : 60);
        // 新建的考试一定是"未发布"——这是"人的决定"的初始值
        exam.setStatus(0);
        exam.setCreatorId(getCurrentUserId());
        examMapper.insert(exam);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(ExamSaveDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException("考试 ID 不能为空");
        }
        Exam exam = examMapper.selectById(dto.getId());
        if (exam == null) {
            throw new BusinessException("考试不存在");
        }
        validate(dto);
        // 逐字段覆盖：status、creatorId 保持原值（DTO 里根本没有这两个字段）
        exam.setName(dto.getName().trim());
        exam.setPaperId(dto.getPaperId());
        exam.setStartTime(dto.getStartTime());
        exam.setEndTime(dto.getEndTime());
        exam.setDuration(dto.getDuration() != null ? dto.getDuration() : 60);
        exam.setPassScore(dto.getPassScore() != null ? dto.getPassScore() : 60);
        examMapper.updateById(exam);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Exam exam = examMapper.selectById(id);
        if (exam == null) {
            throw new BusinessException("考试不存在");
        }
        examMapper.deleteById(id);
        // 两处写库 → 必须加事务（本周实测漏过一次）
        examStudentMapper.delete(new LambdaQueryWrapper<ExamStudent>()
                .eq(ExamStudent::getExamId, id));
    }

    // ================= 状态流转 =================

    @Override
    public void publish(Long id) {
        Exam exam = examMapper.selectById(id);
        if (exam == null) {
            throw new BusinessException("考试不存在");
        }
        // 先判"是否已发布"，再判"有没有考生"——决定用户的下一步动作
        if (exam.getStatus() != null && exam.getStatus() == 1) {
            throw new BusinessException("考试已发布");
        }
        long studentCount = examStudentMapper.selectCount(
                new LambdaQueryWrapper<ExamStudent>().eq(ExamStudent::getExamId, id));
        if (studentCount == 0) {
            throw new BusinessException("考试未分配考生，无法发布");
        }
        exam.setStatus(1);
        examMapper.updateById(exam);
    }

    @Override
    public void unpublish(Long id) {
        Exam exam = examMapper.selectById(id);
        if (exam == null) {
            throw new BusinessException("考试不存在");
        }
        if (exam.getStatus() != null && exam.getStatus() == 0) {
            throw new BusinessException("考试未发布");
        }
        // 用事实判断：开始时间过了吗？一句判断同时挡住"进行中"和"已结束"
        if (exam.getStartTime() != null && exam.getStartTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException("考试已开始，无法撤销发布");
        }
        exam.setStatus(0);
        examMapper.updateById(exam);
    }

    // ================= 考生分配 =================

    @Override
    public List<ExamStudentVO> listStudents(Long examId) {
        List<ExamStudent> relations = examStudentMapper.selectList(
                new LambdaQueryWrapper<ExamStudent>().eq(ExamStudent::getExamId, examId));
        if (relations.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> ids = relations.stream()
                .map(ExamStudent::getStudentId).distinct().collect(Collectors.toList());
        Map<Long, SysUser> userMap = new HashMap<>();
        sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>().in(SysUser::getId, ids))
                .forEach(u -> userMap.put(u.getId(), u));

        List<ExamStudentVO> result = new ArrayList<>();
        for (ExamStudent es : relations) {
            SysUser u = userMap.get(es.getStudentId());
            ExamStudentVO vo = new ExamStudentVO();
            vo.setUserId(es.getStudentId());
            // 用户被删除时兜底成空字符串（界面不崩，但问题应该在写入时拦住）
            vo.setUsername(u != null ? u.getUsername() : "");
            vo.setRealName(u != null ? u.getRealName() : "");
            vo.setStatus(u != null ? u.getStatus() : null);
            vo.setCreatedAt(es.getCreatedAt());
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveStudents(Long examId, ExamStudentDTO dto) {
        Exam exam = examMapper.selectById(examId);
        if (exam == null) {
            throw new BusinessException("考试不存在");
        }
        // 全量替换考生
        examStudentMapper.delete(new LambdaQueryWrapper<ExamStudent>()
                .eq(ExamStudent::getExamId, examId));
        // 空数组是合法输入，表示"清空考生名单"
        if (dto.getStudentIds() != null && !dto.getStudentIds().isEmpty()) {
            // 校验放在 delete 之后、insert 之前：校验失败会整体回滚，名单不会被真清空
            validateStudents(dto.getStudentIds());
            for (Long studentId : dto.getStudentIds()) {
                ExamStudent es = new ExamStudent();
                es.setExamId(examId);
                es.setStudentId(studentId);
                examStudentMapper.insert(es);
            }
        }
    }

    @Override
    public void removeStudent(Long examId, Long studentId) {
        // 幂等：删一个本来就不存在的关系也返回成功（调用者的意图已达成）
        examStudentMapper.delete(new LambdaQueryWrapper<ExamStudent>()
                .eq(ExamStudent::getExamId, examId)
                .eq(ExamStudent::getStudentId, studentId));
    }

    @Override
    public List<ExamStudentVO> listAllStudents() {
        // 查角色为 STUDENT 的用户
        List<SysUserRole> studentRoles = sysUserRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getRoleId, STUDENT_ROLE_ID));
        if (studentRoles.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> studentIds = studentRoles.stream()
                .map(SysUserRole::getUserId).distinct().collect(Collectors.toList());
        List<SysUser> users = sysUserMapper.selectList(
                new LambdaQueryWrapper<SysUser>().in(SysUser::getId, studentIds));
        return users.stream().map(u -> {
            ExamStudentVO vo = new ExamStudentVO();
            vo.setUserId(u.getId());
            vo.setUsername(u.getUsername());
            vo.setRealName(u.getRealName());
            vo.setStatus(u.getStatus());
            vo.setCreatedAt(u.getCreatedAt());
            return vo;
        }).collect(Collectors.toList());
    }

    // ================= 学生视角：我的考试与答题数据 =================

    @Override
    public List<MyExamVO> myExams() {
        Long studentId = getCurrentUserId();
        if (studentId == null) {
            throw new BusinessException("登录已失效，请重新登录");
        }
        // 第一步：从关联表反查"分配给我的考试 id"——这是学生能看到哪些考试的唯一依据
        List<ExamStudent> mine = examStudentMapper.selectList(
                new LambdaQueryWrapper<ExamStudent>().eq(ExamStudent::getStudentId, studentId));
        if (mine.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> examIds = mine.stream().map(ExamStudent::getExamId).collect(Collectors.toList());
        // 第二步：只取已发布的考试。未发布的考试不该被学生看到
        List<Exam> exams = examMapper.selectList(new LambdaQueryWrapper<Exam>()
                .in(Exam::getId, examIds)
                .eq(Exam::getStatus, 1)
                .orderByAsc(Exam::getStartTime));
        if (exams.isEmpty()) {
            return Collections.emptyList();
        }
        // 第三步：一次性取试卷与题目数，避免逐条查库
        Set<Long> paperIds = exams.stream().map(Exam::getPaperId).collect(Collectors.toSet());
        Map<Long, Paper> paperMap = paperMapper.selectBatchIds(paperIds).stream()
                .collect(Collectors.toMap(Paper::getId, p -> p));
        Map<Long, Long> countMap = getPaperQuestionCountMap();
        // 一次查出"我交过卷的考试"，避免逐场查库
        Map<Long, ExamResult> resultMap = examResultMapper.selectList(
                        new LambdaQueryWrapper<ExamResult>().eq(ExamResult::getStudentId, studentId))
                .stream().collect(Collectors.toMap(ExamResult::getExamId, r -> r, (a, b) -> a));
        LocalDateTime now = LocalDateTime.now();
        List<MyExamVO> result = new ArrayList<>();
        for (Exam exam : exams) {
            result.add(toMyExamVO(exam, paperMap.get(exam.getPaperId()), countMap, resultMap.get(exam.getId()), now));
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExamPaperVO start(Long examId) {
        Long studentId = getCurrentUserId();
        if (studentId == null) {
            throw new BusinessException("登录已失效，请重新登录");
        }
        Exam exam = examMapper.selectById(examId);
        if (exam == null) {
            throw new BusinessException("考试不存在");
        }
        if (exam.getStatus() == null || exam.getStatus() != 1) {
            throw new BusinessException("考试尚未发布");
        }
        // 数据级过滤：当前学生必须被分配到这场考试，否则拿到 examId 也进不来
        List<ExamStudent> relations = examStudentMapper.selectList(new LambdaQueryWrapper<ExamStudent>()
                .eq(ExamStudent::getExamId, examId)
                .eq(ExamStudent::getStudentId, studentId));
        if (relations.isEmpty()) {
            throw new BusinessException("你没有被分配到这场考试");
        }
        ExamStudent relation = relations.get(0);
        Long submitted = examResultMapper.selectCount(new LambdaQueryWrapper<ExamResult>()
                .eq(ExamResult::getExamId, examId)
                .eq(ExamResult::getStudentId, studentId));
        if (submitted != null && submitted > 0) {
            throw new BusinessException("你已交过卷，不能再次进入");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(exam.getStartTime())) {
            throw new BusinessException("考试尚未开始");
        }
        if (now.isAfter(exam.getEndTime())) {
            throw new BusinessException("考试已结束");
        }
        // 只写第一次：WHERE start_time IS NULL 让"首次进入"这件事由一条语句原子完成。
        // 刷新页面 / 切后台再回来 / 并发进入都不会重置开考时刻，剩余时间才能接着走。
        if (relation.getStartTime() == null) {
            examStudentMapper.update(null, new LambdaUpdateWrapper<ExamStudent>()
                    .eq(ExamStudent::getExamId, examId)
                    .eq(ExamStudent::getStudentId, studentId)
                    .isNull(ExamStudent::getStartTime)
                    .set(ExamStudent::getStartTime, now));
        }
        LocalDateTime startTime = relation.getStartTime() == null ? now : relation.getStartTime();
        LocalDateTime deadline = calcDeadline(exam, startTime);
        Paper paper = paperMapper.selectById(exam.getPaperId());
        if (paper == null) {
            throw new BusinessException("试卷不存在，请联系教师");
        }
        List<PaperQuestion> paperQuestions = paperQuestionMapper.selectList(
                new LambdaQueryWrapper<PaperQuestion>()
                        .eq(PaperQuestion::getPaperId, paper.getId())
                        .orderByAsc(PaperQuestion::getSeq));
        List<ExamQuestionVO> questions = buildQuestions(paperQuestions);
        ExamPaperVO vo = new ExamPaperVO();
        vo.setExamId(exam.getId());
        vo.setExamName(exam.getName());
        vo.setDuration(exam.getDuration());
        vo.setTotalScore(paper.getTotalScore());
        vo.setPassScore(exam.getPassScore());
        vo.setStartTime(exam.getStartTime());
        vo.setEndTime(exam.getEndTime());
        // 剩余秒数按个人截止时刻算，而不是按考场窗口算
        vo.setRemainingSeconds(Math.max(0, Duration.between(now, deadline).getSeconds()));
        vo.setQuestionCount(questions.size());
        vo.setQuestions(questions);
        return vo;
    }

    /**
     * 个人交卷截止时刻 = min(考试结束时间, 开考时间 + 考试时长)。
     *
     * 两个条件都要满足：考满个人时长（60 分钟）就结束；考场窗口先关也结束。
     */
    private LocalDateTime calcDeadline(Exam exam, LocalDateTime startTime) {
        LocalDateTime personal = startTime.plusMinutes(exam.getDuration());
        return personal.isBefore(exam.getEndTime()) ? personal : exam.getEndTime();
    }

    /** 学生视角的列表项：五种状态由「是否交卷 + 当前时间」共同决定 */
    private MyExamVO toMyExamVO(Exam exam, Paper paper, Map<Long, Long> countMap,
                                ExamResult examResult, LocalDateTime now) {
        MyExamVO vo = new MyExamVO();
        vo.setId(exam.getId());
        vo.setName(exam.getName());
        vo.setPaperName(paper != null ? paper.getName() : "");
        vo.setStartTime(exam.getStartTime());
        vo.setEndTime(exam.getEndTime());
        vo.setDuration(exam.getDuration());
        vo.setPassScore(exam.getPassScore());
        vo.setTotalScore(paper != null ? paper.getTotalScore() : null);
        vo.setQuestionCount(countMap.getOrDefault(exam.getPaperId(), 0L).intValue());
        boolean submitted = examResult != null;
        vo.setSubmitted(submitted);
        vo.setMyScore(examResult != null ? examResult.getTotalScore() : null);

        if (submitted) {
            if (now.isAfter(exam.getEndTime())) {
                vo.setStatusName("已参加已结束");
                vo.setCanEnter(false);
                vo.setCanViewResult(true);
                vo.setEnterHint("考试已结束，可查看成绩与解析");
            } else {
                vo.setStatusName("已参加正在进行");
                vo.setCanEnter(false);
                vo.setCanViewResult(false);
                vo.setEnterHint("已交卷，等待考试结束");
            }
        } else {
            if (now.isBefore(exam.getStartTime())) {
                vo.setStatusName("未参加未开始");
                vo.setCanEnter(false);
                vo.setCanViewResult(false);
                vo.setEnterHint("考试尚未开始，请等待");
            } else if (now.isAfter(exam.getEndTime())) {
                vo.setStatusName("未参加已结束");
                vo.setCanEnter(false);
                vo.setCanViewResult(false);
                vo.setEnterHint("未参加考试，请联系任课老师");
            } else {
                vo.setStatusName("未参加正在进行");
                vo.setCanEnter(true);
                vo.setCanViewResult(false);
                vo.setEnterHint("");
            }
        }
        return vo;
    }

    /** 每份试卷的题目数（查全量 + 内存分组，与第 8、9 周的同类实现一致） */
    private Map<Long, Long> getPaperQuestionCountMap() {
        return paperQuestionMapper.selectList(null).stream()
                .collect(Collectors.groupingBy(PaperQuestion::getPaperId, Collectors.counting()));
    }

    /** 把试卷的关联记录转成"学生视角"的题目：只取答题需要的字段，不带 answer 与 analysis */
    private List<ExamQuestionVO> buildQuestions(List<PaperQuestion> relations) {
        if (relations.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> questionIds = relations.stream()
                .map(PaperQuestion::getQuestionId).collect(Collectors.toList());
        Map<Long, Question> questionMap = questionMapper.selectBatchIds(questionIds).stream()
                .collect(Collectors.toMap(Question::getId, q -> q));
        List<ExamQuestionVO> list = new ArrayList<>();
        for (PaperQuestion relation : relations) {
            Question q = questionMap.get(relation.getQuestionId());
            if (q == null) {
                continue;
            }
            ExamQuestionVO vo = new ExamQuestionVO();
            vo.setQuestionId(q.getId());
            vo.setSeq(relation.getSeq());
            vo.setType(q.getType());
            vo.setStem(q.getContent());
            vo.setOptions(q.getOptions());
            vo.setScore(relation.getScore());
            list.add(vo);
        }
        return list;
    }

    // ================= 私有工具方法 =================

    /** 校验闸门：save() 与 update() 共用 */
    private void validate(ExamSaveDTO dto) {
        if (!StringUtils.hasText(dto.getName())) {
            throw new BusinessException("考试名称不能为空");
        }
        if (dto.getName().trim().length() > 100) {
            throw new BusinessException("考试名称不能超过 100 个字");
        }
        if (dto.getPaperId() == null) {
            throw new BusinessException("请选择关联试卷");
        }
        // 引用完整性：考试 → 试卷，这条校验是实测后补上的
        if (paperMapper.selectById(dto.getPaperId()) == null) {
            throw new BusinessException("试卷不存在或已被删除");
        }
        if (dto.getStartTime() == null || dto.getEndTime() == null) {
            throw new BusinessException("请设置开始和结束时间");
        }
        if (dto.getStartTime().isAfter(dto.getEndTime())) {
            throw new BusinessException("开始时间不能晚于结束时间");
        }
    }

    /** 校验待分配的学生：必须存在，且角色为 STUDENT（避免把管理员分配成考生） */
    private void validateStudents(List<Long> studentIds) {
        List<Long> ids = studentIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            throw new BusinessException("学生 ID 不能为空");
        }
        Set<Long> existIds = sysUserMapper.selectList(
                        new LambdaQueryWrapper<SysUser>().in(SysUser::getId, ids))
                .stream().map(SysUser::getId).collect(Collectors.toSet());
        List<Long> missing = ids.stream()
                .filter(id -> !existIds.contains(id))
                .collect(Collectors.toList());
        if (!missing.isEmpty()) {
            throw new BusinessException("学生不存在或已被删除：ID " + missing);
        }

        Set<Long> studentRoleIds = sysUserRoleMapper.selectList(
                        new LambdaQueryWrapper<SysUserRole>()
                                .eq(SysUserRole::getRoleId, STUDENT_ROLE_ID)
                                .in(SysUserRole::getUserId, ids))
                .stream().map(SysUserRole::getUserId).collect(Collectors.toSet());
        List<Long> notStudent = ids.stream()
                .filter(id -> !studentRoleIds.contains(id))
                .collect(Collectors.toList());
        if (!notStudent.isEmpty()) {
            throw new BusinessException("以下用户不是学生角色，无法分配：ID " + notStudent);
        }
    }

    /** 动态状态名：由 status + 当前时间算出来，不存库 */
    private String getStatusName(int status, LocalDateTime start, LocalDateTime end) {
        if (status == 0) {
            return "未发布";
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(start)) {
            return "待开始";
        }
        if (now.isAfter(end)) {
            return "已结束";
        }
        return "进行中";
    }

    private Map<Long, String> getPaperNameMap() {
        return paperMapper.selectList(null).stream()
                .collect(Collectors.toMap(Paper::getId, Paper::getName, (a, b) -> a));
    }

    private Map<Long, String> getUserNameMap() {
        return sysUserMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysUser::getId,
                        u -> u.getRealName() != null && StringUtils.hasText(u.getRealName())
                                ? u.getRealName() : u.getUsername(),
                        (a, b) -> a));
    }

    private Map<Long, Long> getStudentCountMap() {
        return examStudentMapper.selectList(null).stream()
                .collect(Collectors.groupingBy(ExamStudent::getExamId, Collectors.counting()));
    }

    private ExamVO toVO(Exam e, Map<Long, String> paperNameMap,
                        Map<Long, String> userNameMap, Map<Long, Long> studentCountMap) {
        ExamVO vo = new ExamVO();
        vo.setId(e.getId());
        vo.setPaperId(e.getPaperId());
        vo.setPaperName(paperNameMap.getOrDefault(e.getPaperId(), ""));
        vo.setName(e.getName());
        vo.setStartTime(e.getStartTime());
        vo.setEndTime(e.getEndTime());
        vo.setDuration(e.getDuration());
        vo.setPassScore(e.getPassScore());
        vo.setStatus(e.getStatus());
        vo.setStatusName(getStatusName(e.getStatus() != null ? e.getStatus() : 0,
                e.getStartTime(), e.getEndTime()));
        vo.setStudentCount(studentCountMap.getOrDefault(e.getId(), 0L).intValue());
        vo.setCreatorId(e.getCreatorId());
        vo.setCreatorName(userNameMap.getOrDefault(e.getCreatorId(), ""));
        vo.setCreatedAt(e.getCreatedAt());
        return vo;
    }

    /** 从 SecurityContext 取当前登录用户名，再查库拿 userId */
    private Long getCurrentUserId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof String username) {
            SysUser user = sysUserMapper.selectOne(
                    new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
            return user != null ? user.getId() : null;
        }
        return null;
    }
}