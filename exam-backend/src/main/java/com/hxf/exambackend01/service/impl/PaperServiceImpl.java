package com.hxf.exambackend01.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hxf.exambackend01.common.BusinessException;
import com.hxf.exambackend01.dto.PaperQueryDTO;
import com.hxf.exambackend01.dto.PaperQuestionDTO;
import com.hxf.exambackend01.dto.PaperSaveDTO;
import com.hxf.exambackend01.dto.RandomPaperDTO;
import com.hxf.exambackend01.dto.RandomRuleDTO;
import com.hxf.exambackend01.entity.Paper;
import com.hxf.exambackend01.entity.PaperQuestion;
import com.hxf.exambackend01.entity.Question;
import com.hxf.exambackend01.entity.QuestionCategory;
import com.hxf.exambackend01.entity.SysUser;
import com.hxf.exambackend01.mapper.PaperMapper;
import com.hxf.exambackend01.mapper.PaperQuestionMapper;
import com.hxf.exambackend01.mapper.QuestionCategoryMapper;
import com.hxf.exambackend01.mapper.QuestionMapper;
import com.hxf.exambackend01.mapper.SysUserMapper;
import com.hxf.exambackend01.service.PaperService;
import com.hxf.exambackend01.vo.PaperDetailVO;
import com.hxf.exambackend01.vo.PaperQuestionVO;
import com.hxf.exambackend01.vo.PaperVO;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 试卷服务实现：本周第一次正式引入事务。
 */
@Service
public class PaperServiceImpl implements PaperService {

    private final PaperMapper paperMapper;
    private final PaperQuestionMapper paperQuestionMapper;
    private final QuestionMapper questionMapper;
    private final QuestionCategoryMapper categoryMapper;
    private final SysUserMapper sysUserMapper;

    public PaperServiceImpl(PaperMapper paperMapper,
                            PaperQuestionMapper paperQuestionMapper,
                            QuestionMapper questionMapper,
                            QuestionCategoryMapper categoryMapper,
                            SysUserMapper sysUserMapper) {
        this.paperMapper = paperMapper;
        this.paperQuestionMapper = paperQuestionMapper;
        this.questionMapper = questionMapper;
        this.categoryMapper = categoryMapper;
        this.sysUserMapper = sysUserMapper;
    }

    /** 题型字符串 -> 整数（本周第 4 份拷贝，已记入缺口 G4） */
    private static final Map<String, Integer> TYPE_STR_TO_INT = Map.of(
            "SINGLE", 1, "MULTI", 2, "JUDGE", 3, "FILL", 4, "SHORT", 5);
    /** 下标 0 占位，让「下标 = 题型编号」 */
    private static final String[] TYPE_NAMES = {"", "单选题", "多选题", "判断题", "填空题", "简答题"};
    /** 下标 0 占位，让「下标 = 难度编号」 */
    private static final String[] DIFF_NAMES = {"", "简单", "中等", "困难"};

    // ================= 查询 =================

    @Override
    public Page<PaperVO> page(PaperQueryDTO query) {
        Page<Paper> page = new Page<>(query.getPageNum(), query.getPageSize());
        LambdaQueryWrapper<Paper> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(query.getKeyword()), Paper::getName, query.getKeyword())
                .orderByDesc(Paper::getId);
        Page<Paper> pPage = paperMapper.selectPage(page, wrapper);

        // 一次查出所有试卷的题目数与用户名，避免逐条查库（N+1）
        Map<Long, Long> questionCountMap = getQuestionCountMap();
        Map<Long, String> userNameMap = getUserNameMap();

        Page<PaperVO> voPage = new Page<>(pPage.getCurrent(), pPage.getSize(), pPage.getTotal());
        voPage.setRecords(pPage.getRecords().stream()
                .map(p -> toVO(p, questionCountMap, userNameMap))
                .collect(Collectors.toList()));
        return voPage;
    }

    @Override
    public PaperDetailVO detail(Long id) {
        Paper paper = paperMapper.selectById(id);
        if (paper == null) {
            throw new BusinessException("试卷不存在");
        }
        // 关联记录按 seq 升序——顺序有业务含义，必须显式排序
        List<PaperQuestion> pqs = paperQuestionMapper.selectList(
                new LambdaQueryWrapper<PaperQuestion>()
                        .eq(PaperQuestion::getPaperId, id)
                        .orderByAsc(PaperQuestion::getSeq));

        // 一次 IN 查询把题目全查回来，再放进 Map（又一次消 N+1）
        List<Long> questionIds = pqs.stream()
                .map(PaperQuestion::getQuestionId)
                .collect(Collectors.toList());
        Map<Long, Question> questionMap = new HashMap<>();
        if (!questionIds.isEmpty()) {
            questionMapper.selectList(new LambdaQueryWrapper<Question>().in(Question::getId, questionIds))
                    .forEach(q -> questionMap.put(q.getId(), q));
        }

        Map<Long, String> categoryNameMap = getCategoryNameMap();
        List<PaperQuestionVO> questionVOs = new ArrayList<>();
        for (PaperQuestion pq : pqs) {
            Question q = questionMap.get(pq.getQuestionId());
            // 孤儿题目防御：题目被删了只跳过这一道，不让整个详情崩掉
            if (q == null) {
                continue;
            }
            questionVOs.add(toPaperQuestionVO(q, pq.getSeq(), pq.getScore(), categoryNameMap));
        }

        PaperDetailVO vo = new PaperDetailVO();
        vo.setId(paper.getId());
        vo.setName(paper.getName());
        vo.setDuration(paper.getDuration());
        vo.setTotalScore(paper.getTotalScore());
        vo.setCreatorId(paper.getCreatorId());
        vo.setCreatorName(getUserNameMap().getOrDefault(paper.getCreatorId(), ""));
        vo.setCreatedAt(paper.getCreatedAt());
        vo.setQuestions(questionVOs);
        return vo;
    }

    // ================= 写操作（事务） =================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(PaperSaveDTO dto) {
        validate(dto);
        Paper paper = new Paper();
        paper.setName(dto.getName().trim());
        paper.setDuration(dto.getDuration() != null ? dto.getDuration() : 60);
        // 总分由服务端算，前端连字段都没有
        paper.setTotalScore(calcTotalScore(dto.getQuestions()));
        paper.setCreatorId(getCurrentUserId());
        paperMapper.insert(paper);
        // MyBatis-Plus 插入后会把自增主键回填到实体上，所以这里能拿到 id
        saveQuestions(paper.getId(), dto.getQuestions());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(PaperSaveDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException("试卷 ID 不能为空");
        }
        Paper paper = paperMapper.selectById(dto.getId());
        if (paper == null) {
            throw new BusinessException("试卷不存在");
        }
        validate(dto);
        paper.setName(dto.getName().trim());
        paper.setDuration(dto.getDuration() != null ? dto.getDuration() : 60);
        paper.setTotalScore(calcTotalScore(dto.getQuestions()));
        paperMapper.updateById(paper);

        // 更新关联：全量替换（先删旧，再插入新）。删的时候必须带 paper_id 条件
        paperQuestionMapper.delete(new LambdaQueryWrapper<PaperQuestion>()
                .eq(PaperQuestion::getPaperId, dto.getId()));
        saveQuestions(dto.getId(), dto.getQuestions());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        // paper 有 @TableLogic → 逻辑删除
        paperMapper.deleteById(id);
        // paper_question 没有 @TableLogic → 物理删除
        paperQuestionMapper.delete(new LambdaQueryWrapper<PaperQuestion>()
                .eq(PaperQuestion::getPaperId, id));
    }

    // ================= 随机组卷 =================

    @Override
    public List<PaperQuestionVO> random(RandomPaperDTO dto) {
        if (dto.getRules() == null || dto.getRules().isEmpty()) {
            throw new BusinessException("请至少设置一条抽题规则");
        }
        Map<Long, String> categoryNameMap = getCategoryNameMap();
        List<PaperQuestionVO> result = new ArrayList<>();
        // 已抽中的题目 ID：多条规则之间也不能重复抽到同一道题
        Set<Long> pickedIds = new HashSet<>();
        int seq = 1;

        for (RandomRuleDTO rule : dto.getRules()) {
            Integer type = TYPE_STR_TO_INT.get(rule.getType());
            if (type == null) {
                throw new BusinessException("题型「" + rule.getType() + "」不合法");
            }
            int count = rule.getCount() != null ? rule.getCount() : 0;
            int score = rule.getScore() != null ? rule.getScore() : 5;

            // 按题型 + 可选分类/难度筛选候选题目，并排除前面规则已经抽走的题
            LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<Question>()
                    .eq(Question::getType, type)
                    .eq(dto.getCategoryId() != null, Question::getCategoryId, dto.getCategoryId())
                    .eq(dto.getDifficulty() != null, Question::getDifficulty, dto.getDifficulty())
                    .notIn(!pickedIds.isEmpty(), Question::getId, pickedIds);
            List<Question> candidates = questionMapper.selectList(wrapper);

            if (candidates.size() < count) {
                throw new BusinessException(TYPE_NAMES[type] + "可抽题目不足：需要 " + count
                        + " 道，实际只有 " + candidates.size() + " 道");
            }
            // 随机抽取：打乱顺序后取前 count 条
            Collections.shuffle(candidates);
            for (Question q : candidates.stream().limit(count).collect(Collectors.toList())) {
                pickedIds.add(q.getId());
                result.add(toPaperQuestionVO(q, seq++, score, categoryNameMap));
            }
        }
        return result;
    }

    // ================= 私有工具方法 =================

    /** 总分由服务端按题目分值累加——唯一入口 */
    private int calcTotalScore(List<PaperQuestionDTO> questions) {
        return questions.stream()
                .mapToInt(q -> q.getScore() != null ? q.getScore() : 0)
                .sum();
    }

    /** 逐条插关联 */
    private void saveQuestions(Long paperId, List<PaperQuestionDTO> questions) {
        int index = 1;
        for (PaperQuestionDTO q : questions) {
            PaperQuestion pq = new PaperQuestion();
            pq.setPaperId(paperId);
            pq.setQuestionId(q.getQuestionId());
            pq.setScore(q.getScore() != null ? q.getScore() : 5);
            pq.setSeq(q.getSeq() != null ? q.getSeq() : index);
            paperQuestionMapper.insert(pq);
            index++;
        }
    }

    /** 校验闸门：save() 与 update() 共用 */
    private void validate(PaperSaveDTO dto) {
        if (!StringUtils.hasText(dto.getName())) {
            throw new BusinessException("试卷名称不能为空");
        }
        if (dto.getName().trim().length() > 100) {
            throw new BusinessException("试卷名称不能超过 100 个字");
        }
        if (dto.getQuestions() == null || dto.getQuestions().isEmpty()) {
            throw new BusinessException("试卷至少需要一道题");
        }
        validateQuestionsExist(dto.getQuestions());
    }

    /** 校验题目列表里的题目都真实存在（也排除已被逻辑删除的题目） */
    private void validateQuestionsExist(List<PaperQuestionDTO> questions) {
        List<Long> ids = questions.stream()
                .map(PaperQuestionDTO::getQuestionId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            throw new BusinessException("题目 ID 不能为空");
        }
        // 一次 IN 查询查全部（Question 有 @TableLogic，天然过滤已删除的题）
        Set<Long> existIds = questionMapper.selectList(
                        new LambdaQueryWrapper<Question>().in(Question::getId, ids))
                .stream().map(Question::getId).collect(Collectors.toSet());
        List<Long> missing = ids.stream()
                .filter(id -> !existIds.contains(id))
                .collect(Collectors.toList());
        if (!missing.isEmpty()) {
            throw new BusinessException("题目不存在或已被删除：ID " + missing);
        }
    }

    private Map<Long, Long> getQuestionCountMap() {
        return paperQuestionMapper.selectList(null).stream()
                .collect(Collectors.groupingBy(PaperQuestion::getPaperId, Collectors.counting()));
    }

    private Map<Long, String> getUserNameMap() {
        return sysUserMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysUser::getId,
                        u -> u.getRealName() != null && StringUtils.hasText(u.getRealName())
                                ? u.getRealName() : u.getUsername(),
                        (a, b) -> a));
    }

    private Map<Long, String> getCategoryNameMap() {
        return categoryMapper.selectList(null).stream()
                .collect(Collectors.toMap(QuestionCategory::getId, QuestionCategory::getName, (a, b) -> a));
    }

    private PaperVO toVO(Paper p, Map<Long, Long> questionCountMap, Map<Long, String> userNameMap) {
        PaperVO vo = new PaperVO();
        vo.setId(p.getId());
        vo.setName(p.getName());
        vo.setTotalScore(p.getTotalScore());
        vo.setDuration(p.getDuration());
        vo.setQuestionCount(questionCountMap.getOrDefault(p.getId(), 0L).intValue());
        vo.setCreatorId(p.getCreatorId());
        vo.setCreatorName(userNameMap.getOrDefault(p.getCreatorId(), ""));
        vo.setCreatedAt(p.getCreatedAt());
        return vo;
    }

    private PaperQuestionVO toPaperQuestionVO(Question q, Integer seq, Integer score,
                                              Map<Long, String> categoryNameMap) {
        PaperQuestionVO vo = new PaperQuestionVO();
        vo.setQuestionId(q.getId());
        vo.setSeq(seq);
        vo.setScore(score);
        vo.setStem(q.getContent());
        vo.setType(q.getType());
        if (q.getType() != null && q.getType() >= 1 && q.getType() <= 5) {
            vo.setTypeName(TYPE_NAMES[q.getType()]);
        }
        vo.setDifficulty(q.getDifficulty());
        if (q.getDifficulty() != null && q.getDifficulty() >= 1 && q.getDifficulty() <= 3) {
            vo.setDifficultyName(DIFF_NAMES[q.getDifficulty()]);
        }
        vo.setOptions(q.getOptions());
        vo.setAnswer(q.getAnswer());
        vo.setAnalysis(q.getAnalysis());
        vo.setCategoryName(categoryNameMap.getOrDefault(q.getCategoryId(), ""));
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
