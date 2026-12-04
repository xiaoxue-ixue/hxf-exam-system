package com.hxf.exambackend01.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 教师视角的成绩行 */
@Data
public class StudentResultVO {
    private Long studentId;
    private String username;
    private String realName;
    private Integer objectiveScore;
    private Integer subjectiveScore;
    private Integer totalScore;
    private Integer passScore;
    private Integer paperScore;
    /** 0 待阅卷 1 已完成 */
    private Integer status;
    private String statusName;
    /** 还有几道主观题没给分 */
    private Integer pendingCount;
    private LocalDateTime submitTime;
    /** 仅当 status = 1 时有值 */
    private Boolean isPass;
}
