package com.hxf.exambackend01.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hxf.exambackend01.dto.OperationLogQueryDTO;
import com.hxf.exambackend01.vo.OperationLogVO;

public interface OperationLogService {

    /** 记录一条操作日志：操作人、来源 IP、请求目标由服务内部自动补全。 */
    void record(String module, String action);

    /** 记录一条操作日志，可指定业务目标和详情（例如阅卷分值变化）。 */
    void record(String module, String action, String target, String detail);

    Page<OperationLogVO> page(OperationLogQueryDTO query);
}
