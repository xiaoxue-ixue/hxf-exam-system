package com.hxf.exambackend01.common;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记需要写入操作日志的控制器方法。
 *
 * <p>操作人从 SecurityContext 取，来源 IP 与请求路径由切面从当前请求读取；
 * 不要在注解里放请求参数，避免把密码等敏感信息带入日志。</p>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AuditLog {

    /** 功能模块，例如：用户管理、试卷管理、考试管理。 */
    String module();

    /** 操作动作，例如：新增用户、发布考试、重置密码。 */
    String action();
}
