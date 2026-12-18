package com.hxf.exambackend01.dto;

import lombok.Data;

/**
 * 操作日志分页查询参数。
 */
@Data
public class OperationLogQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    /** 模块精确筛选 */
    private String module;
    /** 操作人 / 动作 / 对象 / 详情 / 模块 关键字 */
    private String keyword;
}
