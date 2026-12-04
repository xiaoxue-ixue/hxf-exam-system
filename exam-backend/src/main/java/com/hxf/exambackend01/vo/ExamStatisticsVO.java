package com.hxf.exambackend01.vo;

import lombok.Data;

import java.util.List;

/** 教师视角的整场统计 */
@Data
public class ExamStatisticsVO {
    /** 应考人数（分配了多少学生） */
    private Integer assignedCount;
    /** 已交卷人数 */
    private Integer submittedCount;
    /** 还有几份卷子待阅 */
    private Integer pendingCount;
    /** 试卷总分 */
    private Integer paperScore;
    private Double avgScore;
    private Integer maxScore;
    private Integer minScore;
    private Integer passCount;
    /** 及格率（百分比，保留一位小数；分母为已交卷人数） */
    private Double passRate;
    private List<ScoreSegmentVO> segments;
    private List<WrongQuestionVO> wrongQuestions;
}
