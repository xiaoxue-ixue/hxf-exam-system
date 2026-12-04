package com.hxf.exambackend01.dto;

import lombok.Data;

/** 个人信息修改：目前只开放真实姓名 */
@Data
public class ProfileUpdateDTO {
    private String realName;
}
