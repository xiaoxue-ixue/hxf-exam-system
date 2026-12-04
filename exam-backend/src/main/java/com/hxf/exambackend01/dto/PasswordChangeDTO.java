package com.hxf.exambackend01.dto;

import lombok.Data;

/** 修改密码：需要旧密码，防止 token 被盗后直接改密码 */
@Data
public class PasswordChangeDTO {
    private String oldPassword;
    private String newPassword;
}
