package com.hxf.exambackend01.dto;

import lombok.Data;

/** 交卷请求里的一道题：题目 ID + 学生答案 */
@Data
public class AnswerItemDTO {
    private Long questionId;
    private String userAnswer;
}
