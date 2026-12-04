package com.hxf.exambackend01.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 试卷列表项：比实体多 questionCount / creatorName，少 deleted（不给前端）。
 */
@Data
public class PaperVO {
    private Long id;
    private String name;
    private Integer totalScore;
    private Integer duration;
    /** 题目数（由 paper_question 统计） */
    private Integer questionCount;
    private Long creatorId;
    private String creatorName;
    private LocalDateTime createdAt;
}
