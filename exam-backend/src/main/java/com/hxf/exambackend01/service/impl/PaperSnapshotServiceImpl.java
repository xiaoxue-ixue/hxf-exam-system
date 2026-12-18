package com.hxf.exambackend01.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hxf.exambackend01.common.BusinessException;
import com.hxf.exambackend01.entity.Exam;
import com.hxf.exambackend01.entity.ExamPaperSnapshot;
import com.hxf.exambackend01.entity.Paper;
import com.hxf.exambackend01.entity.PaperQuestion;
import com.hxf.exambackend01.entity.Question;
import com.hxf.exambackend01.mapper.ExamPaperSnapshotMapper;
import com.hxf.exambackend01.mapper.PaperMapper;
import com.hxf.exambackend01.mapper.PaperQuestionMapper;
import com.hxf.exambackend01.mapper.QuestionMapper;
import com.hxf.exambackend01.service.PaperSnapshotService;
import com.hxf.exambackend01.vo.SnapshotQuestion;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 试卷快照服务：发布考试时把试卷的题目与分值冻结下来。
 *
 * <p>此后教师再改题干、答案、解析或分值，考试里已经开考的试卷内容都不变，
 * 历史成绩的逐题明细也仍按考试发布时的版本展示。</p>
 */
@Service
public class PaperSnapshotServiceImpl implements PaperSnapshotService {

    private final ExamPaperSnapshotMapper snapshotMapper;
    private final PaperMapper paperMapper;
    private final PaperQuestionMapper paperQuestionMapper;
    private final QuestionMapper questionMapper;
    private final ObjectMapper objectMapper;

    public PaperSnapshotServiceImpl(ExamPaperSnapshotMapper snapshotMapper,
                                    PaperMapper paperMapper,
                                    PaperQuestionMapper paperQuestionMapper,
                                    QuestionMapper questionMapper,
                                    ObjectMapper objectMapper) {
        this.snapshotMapper = snapshotMapper;
        this.paperMapper = paperMapper;
        this.paperQuestionMapper = paperQuestionMapper;
        this.questionMapper = questionMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExamPaperSnapshot createOrRefresh(Exam exam) {
        return buildAndSave(exam);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExamPaperSnapshot getOrCreate(Exam exam) {
        if (exam == null || exam.getId() == null) {
            throw new BusinessException("考试不存在，无法读取试卷快照");
        }
        ExamPaperSnapshot existing = snapshotMapper.selectOne(new LambdaQueryWrapper<ExamPaperSnapshot>()
                .eq(ExamPaperSnapshot::getExamId, exam.getId())
                .last("limit 1"));
        if (existing != null) {
            return existing;
        }
        return buildAndSave(exam);
    }

    @Override
    public List<SnapshotQuestion> parseQuestions(ExamPaperSnapshot snapshot) {
        if (snapshot == null || !StringUtils.hasText(snapshot.getQuestionsJson())) {
            return Collections.emptyList();
        }
        try {
            List<SnapshotQuestion> questions = objectMapper.readValue(
                    snapshot.getQuestionsJson(),
                    new TypeReference<List<SnapshotQuestion>>() {});
            return questions == null ? Collections.emptyList() : questions;
        } catch (JsonProcessingException e) {
            throw new BusinessException("试卷快照解析失败，请联系管理员");
        }
    }

    @Override
    public void deleteByExamId(Long examId) {
        snapshotMapper.delete(new LambdaQueryWrapper<ExamPaperSnapshot>()
                .eq(ExamPaperSnapshot::getExamId, examId));
    }

    @Override
    public Map<Long, LocalDateTime> snapshotTimes(Collection<Long> examIds) {
        if (examIds == null || examIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return snapshotMapper.selectList(new LambdaQueryWrapper<ExamPaperSnapshot>()
                        .select(ExamPaperSnapshot::getExamId, ExamPaperSnapshot::getCreatedAt)
                        .in(ExamPaperSnapshot::getExamId, examIds))
                .stream()
                .collect(Collectors.toMap(ExamPaperSnapshot::getExamId, ExamPaperSnapshot::getCreatedAt,
                        (a, b) -> a));
    }

    private ExamPaperSnapshot buildAndSave(Exam exam) {
        if (exam == null || exam.getId() == null) {
            throw new BusinessException("考试不存在，无法冻结试卷快照");
        }
        Paper paper = paperMapper.selectById(exam.getPaperId());
        if (paper == null) {
            throw new BusinessException("试卷不存在或已被删除，无法冻结试卷快照");
        }
        List<PaperQuestion> relations = paperQuestionMapper.selectList(
                new LambdaQueryWrapper<PaperQuestion>()
                        .eq(PaperQuestion::getPaperId, paper.getId())
                        .orderByAsc(PaperQuestion::getSeq));
        if (relations.isEmpty()) {
            throw new BusinessException("试卷没有题目，无法发布考试");
        }
        List<Long> questionIds = relations.stream()
                .map(PaperQuestion::getQuestionId)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, Question> questionMap = questionMapper.selectBatchIds(questionIds).stream()
                .collect(Collectors.toMap(Question::getId, Function.identity(), (a, b) -> a));

        List<SnapshotQuestion> questions = new ArrayList<>();
        int totalScore = 0;
        for (PaperQuestion relation : relations) {
            Question question = questionMap.get(relation.getQuestionId());
            if (question == null) {
                continue;
            }
            SnapshotQuestion snapshotQuestion = new SnapshotQuestion();
            snapshotQuestion.setQuestionId(question.getId());
            snapshotQuestion.setSeq(relation.getSeq());
            snapshotQuestion.setType(question.getType());
            snapshotQuestion.setContent(question.getContent());
            snapshotQuestion.setOptions(question.getOptions());
            snapshotQuestion.setAnswer(question.getAnswer());
            snapshotQuestion.setAnalysis(question.getAnalysis());
            snapshotQuestion.setDifficulty(question.getDifficulty());
            snapshotQuestion.setScore(relation.getScore() == null ? 0 : relation.getScore());
            questions.add(snapshotQuestion);
            totalScore += snapshotQuestion.getScore();
        }
        if (questions.isEmpty()) {
            throw new BusinessException("试卷没有可用题目，无法发布考试");
        }

        String json;
        try {
            json = objectMapper.writeValueAsString(questions);
        } catch (JsonProcessingException e) {
            throw new BusinessException("试卷快照生成失败，请联系管理员");
        }

        snapshotMapper.delete(new LambdaQueryWrapper<ExamPaperSnapshot>()
                .eq(ExamPaperSnapshot::getExamId, exam.getId()));
        ExamPaperSnapshot snapshot = new ExamPaperSnapshot();
        snapshot.setExamId(exam.getId());
        snapshot.setPaperId(paper.getId());
        snapshot.setPaperName(paper.getName());
        snapshot.setTotalScore(totalScore);
        snapshot.setQuestionCount(questions.size());
        snapshot.setQuestionsJson(json);
        snapshot.setCreatedAt(LocalDateTime.now());
        snapshotMapper.insert(snapshot);
        return snapshot;
    }
}
