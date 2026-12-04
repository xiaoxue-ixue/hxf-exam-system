package com.hxf.exambackend01.vo;

import lombok.Data;

/**
 * 逐题明细（教师阅卷 / 学生看解析共用）。
 *
 * <p>教师视角与学生视角在字段上一致，差别只在接口与可见时机的校验：
 * 学生必须交卷且考试结束后才能看到参考答案与解析。</p>
 */
@Data
public class AnswerDetailVO {
    private Long questionId;
    private Integer seq;
    private Integer type;
    private String typeName;
    private String stem;
    private String options;
    private String studentAnswer;
    /** 参考答案 */
    private String correctAnswer;
    private String analysis;
    private Integer maxScore;
    /** 该题得分；主观题未阅时为 null */
    private Integer score;
    /** 客观题是否正确；主观题为 null */
    private Integer isCorrect;
    /** 是否为客观题（true 表示系统自动判分、教师不可改） */
    private Boolean objective;
}
