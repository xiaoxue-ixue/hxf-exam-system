package com.hxf.exambackend01.vo;

import lombok.Data;

/**
 * 学生视角的题目（答题页用）。
 *
 * <p>只包含"答题需要看到的字段"。与教师端的 {@link QuestionVO} 相比，
 * 这里没有 answer、analysis、creatorName、difficultyName——
 * 学生答题时不能拿到标准答案与解析。</p>
 *
 * <p>options 仍是原始的 JSON 字符串（与教师端一致），由前端解析后渲染；
 * 判断题（type=3）与填空、简答题的 options 为空，选项由前端按题型自行构造。</p>
 */
@Data
public class ExamQuestionVO {
    private Long questionId;
    /** 在试卷中的顺序（从 1 开始） */
    private Integer seq;
    /** 1 单选、2 多选、3 判断、4 填空、5 简答 */
    private Integer type;
    /** 题干 */
    private String stem;
    /** 选项 JSON 字符串，仅选择题有值 */
    private String options;
    /** 该题在试卷中的分值（来自 paper_question.score，不是 question.score） */
    private Integer score;
}
