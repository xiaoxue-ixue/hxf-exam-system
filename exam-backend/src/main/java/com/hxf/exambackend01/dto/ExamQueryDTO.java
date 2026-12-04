package com.hxf.exambackend01.dto;

import lombok.Data;

/**
 * 考试分页查询参数。
 */
@Data
public class ExamQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    /** 考试名称关键字 */
    private String keyword;
}
