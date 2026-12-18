package com.hxf.exambackend01.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hxf.exambackend01.common.R;
import com.hxf.exambackend01.dto.OperationLogQueryDTO;
import com.hxf.exambackend01.service.OperationLogService;
import com.hxf.exambackend01.vo.OperationLogVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 操作日志：管理员查看关键操作与阅卷留痕。
 */
@RestController
@RequestMapping("/operation-log")
@PreAuthorize("hasRole('ADMIN')")
public class OperationLogController {

    private final OperationLogService operationLogService;

    public OperationLogController(OperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    @GetMapping("/page")
    public R<Page<OperationLogVO>> page(OperationLogQueryDTO query) {
        return R.success(operationLogService.page(query));
    }
}
