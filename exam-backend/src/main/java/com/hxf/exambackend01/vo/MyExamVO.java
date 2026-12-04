package com.hxf.exambackend01.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学生视角的考试列表项（「我的考试」）。
 *
 * <p>与教师端的 {@link ExamVO} 是两个不同的 VO：教师看的是"我发布的考试"，
 * 字段里有创建人、考生数；学生看的是"分配给我的考试"，字段里有能否进入。</p>
 */
@Data
public class MyExamVO {
    private Long id;
    private String name;
    private String paperName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    /** 考试时长（分钟），用于展示 */
    private Integer duration;
    private Integer passScore;
    /** 试卷总分 */
    private Integer totalScore;
    /** 试卷题目数 */
    private Integer questionCount;
    /**
     * 五种状态：未参加未开始 / 未参加正在进行 / 未参加已结束 /
     * 已参加正在进行 / 已参加已结束（未发布的考试不会返回）
     */
    private String statusName;
    /** 当前是否可以进入答题 */
    private Boolean canEnter;
    /** 不能进入的原因（可进入时为空串） */
    private String enterHint;
    /** 是否已经交卷 */
    private Boolean submitted;
    /** 是否可以查看成绩与解析（已交卷且考试已结束） */
    private Boolean canViewResult;
    /** 已交卷时的当前总分；未交卷为 null */
    private Integer myScore;
}
