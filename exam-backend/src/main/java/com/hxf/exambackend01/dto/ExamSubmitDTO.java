package com.hxf.exambackend01.dto;

import lombok.Data;

import java.util.List;

/** 交卷请求体：学生把整张卷子的答案一次性提交上来 */
@Data
public class ExamSubmitDTO {
    private List<AnswerItemDTO> answers;
}
