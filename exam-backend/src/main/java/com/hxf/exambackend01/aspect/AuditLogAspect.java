package com.hxf.exambackend01.aspect;

import com.hxf.exambackend01.common.AuditLog;
import com.hxf.exambackend01.service.OperationLogService;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 操作日志切面：只记录控制器方法成功返回后的动作。
 *
 * <p>日志写入失败不改变业务操作结果，错误会写入应用日志。</p>
 */
@Aspect
@Component
public class AuditLogAspect {

    private static final Logger log = LoggerFactory.getLogger(AuditLogAspect.class);

    private final OperationLogService operationLogService;

    public AuditLogAspect(OperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    @AfterReturning("@annotation(auditLog)")
    public void record(AuditLog auditLog) {
        try {
            operationLogService.record(auditLog.module(), auditLog.action());
        } catch (Exception e) {
            log.error("操作日志记录失败：{} / {}", auditLog.module(), auditLog.action(), e);
        }
    }
}
