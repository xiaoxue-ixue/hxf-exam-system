package com.hxf.exambackend01.dto;

import lombok.Data;

import java.util.List;

/**
 * 新增 / 编辑试卷参数。
 * 同一个类服务两个动作：id 为 null 是新增，非 null 是编辑。
 * 注意：没有 totalScore——总分由服务端按题目分值累加，不接受前端传值。
 */
@Data
public class PaperSaveDTO {
    private Long id;
    private String name;
    /** 考试时长（分钟），为空默认 60 */
    private Integer duration;
    /** 题目列表 */
    private List<PaperQuestionDTO> questions;
}
