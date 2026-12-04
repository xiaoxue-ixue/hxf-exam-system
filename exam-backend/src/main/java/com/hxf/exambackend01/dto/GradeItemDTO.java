package com.hxf.exambackend01.dto;

import lombok.Data;

/** 阅卷请求里的一道主观题给分 */
@Data
public class GradeItemDTO {
    private Long questionId;
    private Integer score;
}
