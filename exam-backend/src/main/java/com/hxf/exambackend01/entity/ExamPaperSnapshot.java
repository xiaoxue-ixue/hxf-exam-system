package com.hxf.exambackend01.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 考试试卷快照：发布时冻结试卷内容，后续改题、改分、删除题目都不影响这场考试。
 */
@Data
@TableName("exam_paper_snapshot")
public class ExamPaperSnapshot {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long examId;
    private Long paperId;
    private String paperName;
    private Integer totalScore;
    private Integer questionCount;
    /** 冻结题目 JSON。 */
    private String questionsJson;
    private LocalDateTime createdAt;
}
