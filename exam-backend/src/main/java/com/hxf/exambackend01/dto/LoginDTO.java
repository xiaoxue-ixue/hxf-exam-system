package com.hxf.exambackend01.dto;

import lombok.Data;

@Data
public class LoginDTO {
    private String username;
    private String password;
    /**
     * 验证码标识（第 14 周新增）：由 GET /auth/captcha 签发。
     * 正确答案只保存在服务端；前端只回传 id 以及用户输入的字符。
     */
    private String captchaId;
    /** 用户看图填写的字符（第 14 周新增） */
    private String captchaCode;
}
