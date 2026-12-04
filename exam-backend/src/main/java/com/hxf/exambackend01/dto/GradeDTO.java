package com.hxf.exambackend01.dto;

import lombok.Data;

import java.util.List;

/** 阅卷请求体：可以一次只提交部分主观题的分数 */
@Data
public class GradeDTO {
    private List<GradeItemDTO> items;
}
