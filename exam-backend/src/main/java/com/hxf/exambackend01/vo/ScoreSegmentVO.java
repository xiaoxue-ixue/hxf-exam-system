package com.hxf.exambackend01.vo;

import lombok.Data;

/** 一个分数段的人数 */
@Data
public class ScoreSegmentVO {
    private String label;
    private Integer count;

    public ScoreSegmentVO() {
    }

    public ScoreSegmentVO(String label, Integer count) {
        this.label = label;
        this.count = count;
    }
}
