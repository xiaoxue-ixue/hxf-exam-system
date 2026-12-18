package com.hxf.exambackend01.util;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 登录态读取工具：从 Spring Security 上下文中取「当前是谁」。
 *
 * <p>JWT 过滤器把用户名作为 principal 放进了认证信息，所以这里直接取字符串即可；
 * 请求体里带的任何用户 ID 都不可信，需要用用户名去查库换回用户 ID。</p>
 */
public final class SecurityUtil {

    private SecurityUtil() {
    }

    /**
     * 当前登录用户名。
     *
     * <p>未认证、匿名访问、或 principal 不是字符串（例如框架默认的 UserDetails）时返回 null，
     * 调用方据此抛出「登录已失效」或做空值处理。</p>
     */
    public static String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        return principal instanceof String ? (String) principal : null;
    }
}
