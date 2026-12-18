package com.hxf.exambackend01.controller;

import com.hxf.exambackend01.common.R;
import com.hxf.exambackend01.dto.LoginDTO;
import com.hxf.exambackend01.service.AuthService;
import com.hxf.exambackend01.service.CaptchaService;
import com.hxf.exambackend01.vo.CaptchaVO;
import com.hxf.exambackend01.vo.LoginVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口：图形验证码、登录。
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final CaptchaService captchaService;

    public AuthController(AuthService authService, CaptchaService captchaService) {
        this.authService = authService;
        this.captchaService = captchaService;
    }

    /**
     * 签发图形验证码（第 14 周新增）。
     *
     * <p>该接口在 SecurityConfig 中放行：登录页还没有 token 也要能取到验证码。</p>
     */
    @GetMapping("/captcha")
    public R<CaptchaVO> captcha() {
        return R.success(captchaService.generate());
    }

    @PostMapping("/login")
    public R<LoginVO> login(@RequestBody LoginDTO dto) {
        return R.success(authService.login(dto));
    }
}
