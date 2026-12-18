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
    /**
     * 切屏次数（第 14 周新增）。
     *
     * <p>成绩列表只含已交卷的考生，切屏次数在交卷时写入，所以这里为 null
     * 只可能是「第 14 周之前交的卷」；缺考的考生不进这个列表。</p>
     */
    private Integer switchCount;
    /**
     * 是否构成切屏违规（第 14 周新增）。
     *
     * <p>不落库，由 ExamRule.SWITCH_VIOLATION_LIMIT 现算。</p>
     */
    private Boolean switchViolation;
    private LocalDateTime submitTime;
    /** 仅当 status = 1 时有值 */
    private Boolean isPass;
}
