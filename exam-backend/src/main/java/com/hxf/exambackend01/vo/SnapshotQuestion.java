package com.hxf.exambackend01.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 试卷快照中的单题结构，序列化后存 exam_paper_snapshot.questions_json。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SnapshotQuestion {
    private Long questionId;
    private Integer seq;
    private Integer type;
    private String content;
    private String options;
    private String answer;
    private String analysis;
    private Integer difficulty;
    private Integer score;
}
