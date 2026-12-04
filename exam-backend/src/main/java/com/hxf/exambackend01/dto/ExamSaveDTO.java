package com.hxf.exambackend01.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 新增 / 编辑考试参数。
 * 注意：没有 status、没有 creatorId——这两个不是表单字段，只在创建时由服务端写一次。
 */
@Data
public class ExamSaveDTO {
    private Long id;
    private String name;
    private Long paperId;
    /** 开始时间（LocalDateTime，JSON 里是 2026-10-15T09:00:00） */
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    /** 时长（分钟），为空默认 60 */
    private Integer duration;
    /** 及格分，为空默认 60 */
    private Integer passScore;
}
