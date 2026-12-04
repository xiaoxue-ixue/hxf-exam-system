package com.hxf.exambackend01.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 学生答题页所需的数据：考试信息 + 题目列表。
 *
 * <p>由 {@code POST /exam/{id}/start} 返回。这个接口在返回前会做完整校验
 * （已发布、已分配、未交卷、在考试时间内），首次进入还会写入开考时刻；
 * 任何一条不满足都直接抛业务异常拦住。</p>
 */
@Data
public class ExamPaperVO {
    private Long examId;
    private String examName;
    /** 考试时长（分钟） */
    private Integer duration;
    /** 试卷总分 */
    private Integer totalScore;
    private Integer passScore;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    /** 剩余作答秒数（按个人截止时刻 = min(结束时间, 开考时间 + 时长) 计算，已结束则为 0） */
    private Long remainingSeconds;
    private Integer questionCount;
    /** 题目列表（不含答案与解析） */
    private List<ExamQuestionVO> questions;
}