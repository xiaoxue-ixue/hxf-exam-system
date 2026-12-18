package com.hxf.exambackend01.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public R<Void> handleBusinessException(BusinessException e) {
        log.warn("业务异常：{}", e.getMessage());
        return R.error(e.getCode(), e.getMessage());
    }

    /**
     * 权限不足：{@code @PreAuthorize} 拒绝时抛出的异常。
     *
     * <p>方法级鉴权的异常发生在 Controller 方法被调用时，先落到这里；
     * 如果没有这条处理，会被下面的 Exception 兜底成 500「系统异常」。
     * HTTP 状态码保持 200，响应体 code=403，与文档口径一致。</p>
     */
    @ExceptionHandler(AccessDeniedException.class)
    public R<Void> handleAccessDenied(AccessDeniedException e) {
        log.warn("权限不足：{}", e.getMessage());
        return R.error(403, "没有权限执行该操作");
    }

    @ExceptionHandler(Exception.class)
    public R<Void> handleException(Exception e) {
        log.error("系统异常", e);
        return R.error(500, "系统异常，请稍后重试");
    }
}
