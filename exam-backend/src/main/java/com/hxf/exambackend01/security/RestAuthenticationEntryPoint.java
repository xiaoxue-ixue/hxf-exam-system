package com.hxf.exambackend01.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hxf.exambackend01.common.R;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 未登录 / 令牌无效时返回统一结构，而不是 Spring Security 默认的空响应。
 *
 * <p>响应体与业务接口保持一致：{@code {"code":401,"message":"未登录或登录已过期","data":null}}，
 * 前端响应拦截器可以直接展示提示文案。</p>
 */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    public RestAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        R<Void> body = R.error(401, "未登录或登录已过期");
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}