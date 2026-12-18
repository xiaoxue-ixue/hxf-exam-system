package com.hxf.exambackend01.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 考试列表 / 详情项：含 paperName、statusName、studentCount 三个"算出来的"字段。
 */
@Data
public class ExamVO {
    private Long id;
    private Long paperId;
    /** 试卷名（查 paper 表得来） */
    private String paperName;
    private String name;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer duration;
    private Integer passScore;
    /** 原始状态值：0 未发布 / 1 已发布（按钮的显示依据） */
    private Integer status;
    /** 动态状态名：未发布 / 待开始 / 进行中 / 已结束（展示用） */
    private String statusName;
    /** 考生数（统计 exam_student） */
    private Integer studentCount;
    private Long creatorId;
    private String creatorName;
    private LocalDateTime createdAt;
    /** 试卷快照冻结时间；为空表示尚未发布/尚未冻结 */
    private LocalDateTime snapshotCreatedAt;
}
