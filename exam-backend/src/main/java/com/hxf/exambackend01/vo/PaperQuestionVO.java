package com.hxf.exambackend01.vo;

import lombok.Data;

/**
 * 试卷详情 / 随机组卷结果里的一道题：关联信息（seq、score）+ 题目内容。
 * 与 PaperQuestionDTO 字段完全不同——那个是"前端提交什么"，这个是"后端告知什么"。
 */
@Data
public class PaperQuestionVO {
    private Long questionId;
    /** 在这份卷子里的顺序 */
    private Integer seq;
    /** 在这份卷子里的分值 */
    private Integer score;
    /** 题干 */
    private String stem;
    private Integer type;
    private String typeName;
    private Integer difficulty;
    private String difficultyName;
    private String options;
    private String answer;
    private String analysis;
    private String categoryName;
}
