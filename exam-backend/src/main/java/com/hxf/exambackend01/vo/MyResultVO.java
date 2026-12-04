package com.hxf.exambackend01.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 学生视角的成绩汇总（自己看自己这一场） */
@Data
public class MyResultVO {
    private Long examId;
    private String examName;
    /** 试卷总分 */
    private Integer paperScore;
    private Integer passScore;
    private Integer objectiveScore;
    private Integer subjectiveScore;
    /** 当前总分（主观题未阅完时只是客观题部分） */
    private Integer totalScore;
    /** 0 待阅卷 1 已完成 */
    private Integer status;
    private String statusName;
    private LocalDateTime submitTime;
    /** 仅当 status = 1 时有值 */
    private Boolean isPass;
}
