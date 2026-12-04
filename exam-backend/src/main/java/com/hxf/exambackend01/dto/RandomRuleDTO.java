package com.hxf.exambackend01.dto;

import lombok.Data;

/**
 * 单条抽题规则：题型 + 数量 + 每题分值。
 */
@Data
public class RandomRuleDTO {
    /** 前端传字符串题型，如 "SINGLE" */
    private String type;
    /** 抽几道 */
    private Integer count;
    /** 每题分值 */
    private Integer score;
}
