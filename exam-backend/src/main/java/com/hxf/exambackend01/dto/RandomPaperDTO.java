package com.hxf.exambackend01.dto;

import lombok.Data;

import java.util.List;

/**
 * 随机组卷参数：规则列表 + 可选的分类 / 难度限定。
 */
@Data
public class RandomPaperDTO {
    private List<RandomRuleDTO> rules;
    /** 限定分类，null 表示不限 */
    private Long categoryId;
    /** 限定难度，null 表示不限 */
    private Integer difficulty;
}
