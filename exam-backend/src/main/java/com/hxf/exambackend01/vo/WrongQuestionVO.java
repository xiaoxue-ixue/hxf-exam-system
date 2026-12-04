package com.hxf.exambackend01.vo;

import lombok.Data;

/** 高频错题：某道客观题在这场考试里被多少人做错 */
@Data
public class WrongQuestionVO {
    private Long questionId;
    private Integer seq;
    private Integer type;
    private String typeName;
    private String stem;
    private Integer wrongCount;
    /** 参与统计的交卷人数（分母） */
    private Integer totalCount;
    /** 正确率（百分比，保留一位小数） */
    private Double accuracy;
}
