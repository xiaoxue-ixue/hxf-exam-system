package com.hxf.exambackend01.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 考生项：账号、姓名、状态。
 */
@Data
public class ExamStudentVO {
    private Long userId;
    private String username;
    private String realName;
    /** 用户状态 0 禁用 / 1 启用 */
    private Integer status;
    private LocalDateTime createdAt;
}
