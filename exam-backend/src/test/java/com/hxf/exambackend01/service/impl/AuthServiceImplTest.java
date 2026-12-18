package com.hxf.exambackend01.service.impl;

import com.hxf.exambackend01.common.BusinessException;
import com.hxf.exambackend01.dto.LoginDTO;
import com.hxf.exambackend01.mapper.SysRoleMapper;
import com.hxf.exambackend01.mapper.SysUserMapper;
import com.hxf.exambackend01.mapper.SysUserRoleMapper;
import com.hxf.exambackend01.service.CaptchaService;
import com.hxf.exambackend01.util.JwtUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * 登录服务的纯单元测试（Mockito 替身，不启动 Spring、不连数据库）。
 *
 * <p>只锁「验证码是登录的前置条件，且验证码不通过时不能查账号」这一条；
 * 完整的账号密码与角色解析由集成测试覆盖。</p>
 */
class AuthServiceImplTest {

    @Test
    @DisplayName("验证码不通过：登录在查账号之前就被拦住，且不触碰数据库")
    void loginRejectedByCaptcha() {
        SysUserMapper userMapper = mock(SysUserMapper.class);
        SysUserRoleMapper userRoleMapper = mock(SysUserRoleMapper.class);
        SysRoleMapper roleMapper = mock(SysRoleMapper.class);
        CaptchaService captchaService = mock(CaptchaService.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        JwtUtil jwtUtil = mock(JwtUtil.class);
        doThrow(new BusinessException("验证码错误"))
                .when(captchaService).verify(any(), any());

        AuthServiceImpl authService = new AuthServiceImpl(userMapper, userRoleMapper, roleMapper,
                captchaService, passwordEncoder, jwtUtil);
        LoginDTO dto = new LoginDTO();
        dto.setUsername("admin");
        dto.setPassword("123456");
        dto.setCaptchaId("captcha-id");
        dto.setCaptchaCode("XXXX");

        BusinessException e = assertThrows(BusinessException.class, () -> authService.login(dto));
        assertEquals("验证码错误", e.getMessage());
        verify(captchaService).verify("captcha-id", "XXXX");
        verifyNoInteractions(userMapper, userRoleMapper, roleMapper, passwordEncoder, jwtUtil);
    }

    @Test
    @DisplayName("请求体为空：先报请输入验证码，不进入验证码服务与数据库")
    void nullDtoRejected() {
        SysUserMapper userMapper = mock(SysUserMapper.class);
        CaptchaService captchaService = mock(CaptchaService.class);
        AuthServiceImpl authService = new AuthServiceImpl(userMapper,
                mock(SysUserRoleMapper.class), mock(SysRoleMapper.class), captchaService,
                mock(PasswordEncoder.class), mock(JwtUtil.class));

        BusinessException e = assertThrows(BusinessException.class, () -> authService.login(null));
        assertEquals("请输入验证码", e.getMessage());
        verifyNoInteractions(userMapper, captchaService);
    }
}
