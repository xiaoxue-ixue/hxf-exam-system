package com.hxf.exambackend01.dto;

import lombok.Data;

import java.util.List;

/**
 * 分配考生参数：只有一个字段，但用对象包一层——将来加字段不动接口签名。
 */
@Data
public class ExamStudentDTO {
    private List<Long> studentIds;
}
