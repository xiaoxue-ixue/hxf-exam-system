package com.hxf.exambackend01.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("exam_student")
public class ExamStudent {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long examId;
    private Long studentId;
    /** 开考时间：学生首次进入答题页时写入；为空表示还没开始答题 */
    private LocalDateTime startTime;
    /**
     * 切屏次数（第 14 周新增）：学生端在答题过程中只在本机计数，交卷时随答卷一起上报。
     *
     * <p>为 null 表示「没有上报过」（例如第 14 周之前交的卷），
     * 与 0（上报了、一次都没切）不是一回事。</p>
     */
    private Integer switchCount;
    private LocalDateTime createdAt;
}
