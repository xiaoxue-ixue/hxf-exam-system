package com.hxf.exambackend01.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 试卷详情：基本信息 + 题目列表（预览与编辑回填共用）。
 */
@Data
public class PaperDetailVO {
    private Long id;
    private String name;
    private Integer duration;
    private Integer totalScore;
    private Long creatorId;
    private String creatorName;
    private LocalDateTime createdAt;
    private List<PaperQuestionVO> questions;
}
