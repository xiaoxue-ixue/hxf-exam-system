package com.hxf.exambackend01.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

/** 成绩单导出的 Excel 行模型 */
@Data
public class ExamResultExcelDTO {
    @ExcelProperty("账号")
    private String username;
    @ExcelProperty("姓名")
    private String realName;
    @ExcelProperty("客观题得分")
    private Integer objectiveScore;
    @ExcelProperty("主观题得分")
    private Integer subjectiveScore;
    @ExcelProperty("总分")
    private Integer totalScore;
    @ExcelProperty("及格分")
    private Integer passScore;
    @ExcelProperty("是否及格")
    private String passText;
    @ExcelProperty("状态")
    private String statusName;
    @ExcelProperty("切屏次数")
    private Integer switchCount;
    @ExcelProperty("切屏违规")
    private String switchViolationText;
    @ExcelProperty("交卷时间")
    private String submitTime;
}
