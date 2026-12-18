package com.hxf.exambackend01.util;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 登录态读取工具的单元测试（纯单元）。
 *
 * <p>{@code SecurityUtil} 读的是线程级的 {@code SecurityContext}，所以每个用例结束时
 * 必须清理上下文，否则上一个用例留下的认证信息会污染下一个。</p>
 */
class SecurityUtilTest {

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("没有认证信息时返回 null（未登录）")
    void noAuthentication() {
        assertNull(SecurityUtil.currentUsername());
    }

    @Test
    @DisplayName("已认证时返回用户名")
    void authenticated() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin", null, List.of()));
        assertEquals("admin", SecurityUtil.currentUsername());
    }

    @Test
    @DisplayName("principal 不是字符串时返回 null（不硬转，避免 ClassCastException）")
    void principalIsNotString() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new Object(), null, List.of()));
        assertNull(SecurityUtil.currentUsername());
    }

    @Test
    @DisplayName("匿名认证返回 null：不能把 anonymousUser 当登录用户名")
    void anonymousAuthentication() {
        SecurityContextHolder.getContext().setAuthentication(
                new AnonymousAuthenticationToken("key", "anonymousUser",
                        List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));
        assertNull(SecurityUtil.currentUsername());
    }

    @Test
    @DisplayName("认证信息未通过认证（未经认证的 token）返回 null")
    void notAuthenticated() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin", "123456"));
        assertNull(SecurityUtil.currentUsername());
    }
}
