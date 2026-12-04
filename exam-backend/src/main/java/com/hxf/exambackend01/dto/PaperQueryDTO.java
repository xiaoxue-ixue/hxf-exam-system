package com.hxf.exambackend01.dto;

import lombok.Data;

/**
 * 试卷分页查询参数：本周只有一个关键字筛选条件。
 */
@Data
public class PaperQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    /** 试卷名称关键字 */
    private String keyword;
}
