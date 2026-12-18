package com.hxf.exambackend01.dto;

import lombok.Data;

import java.util.List;

/** 交卷请求体：学生把整张卷子的答案一次性提交上来 */
@Data
public class ExamSubmitDTO {
    private List<AnswerItemDTO> answers;
    /**
     * 本机累计的切屏次数（第 14 周新增）。
     *
     * <p>答题过程中切屏次数只在学生端本机累加，交卷时随答卷一起上报；
     * 没走到交卷就退出时这一次的次数会丢失（记入本周缺口）。</p>
     */
    private Integer switchCount;
}
