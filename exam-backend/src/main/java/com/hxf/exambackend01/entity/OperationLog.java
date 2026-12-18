package com.hxf.exambackend01.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作日志 / 审计记录。
 */
@Data
@TableName("operation_log")
public class OperationLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 操作人用户 ID；系统自动记录时可能为空 */
    private Long operatorId;
    /** 操作人姓名，缺姓名时存账号 */
    private String operatorName;
    /** 功能模块 */
    private String module;
    /** 操作动作 */
    private String action;
    /** 操作对象或请求的接口 */
    private String target;
    /** 操作详情，例如阅卷前后的分值变化 */
    private String detail;
    /** 来源 IP */
    private String ip;
    private LocalDateTime createdAt;
}
