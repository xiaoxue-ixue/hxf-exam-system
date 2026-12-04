package com.hxf.exambackend01.vo;

import lombok.Data;

/** 当前登录用户的个人信息 */
@Data
public class ProfileVO {
    private Long id;
    private String username;
    private String realName;
    /** ADMIN / TEACHER / STUDENT */
    private String role;
    private String roleName;
}
