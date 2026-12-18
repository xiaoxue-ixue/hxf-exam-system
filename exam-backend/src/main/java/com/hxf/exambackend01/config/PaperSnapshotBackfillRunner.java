package com.hxf.exambackend01.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hxf.exambackend01.entity.Exam;
import com.hxf.exambackend01.mapper.ExamMapper;
import com.hxf.exambackend01.service.PaperSnapshotService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 历史已发布考试的试卷快照回填。
 *
 * <p>只在应用启动时做一次检查；已有快照的考试直接跳过。
 * 单场考试回填失败不影响启动，错误写入应用日志。</p>
 */
@Component
public class PaperSnapshotBackfillRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PaperSnapshotBackfillRunner.class);

    private final ExamMapper examMapper;
    private final PaperSnapshotService paperSnapshotService;

    public PaperSnapshotBackfillRunner(ExamMapper examMapper, PaperSnapshotService paperSnapshotService) {
        this.examMapper = examMapper;
        this.paperSnapshotService = paperSnapshotService;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<Exam> exams = examMapper.selectList(
                new LambdaQueryWrapper<Exam>().eq(Exam::getStatus, 1));
        for (Exam exam : exams) {
            try {
                paperSnapshotService.getOrCreate(exam);
            } catch (Exception e) {
                log.warn("考试 {} 的试卷快照回填失败：{}", exam.getId(), e.getMessage());
            }
        }
        log.info("试卷快照回填检查完成，共检查 {} 场已发布考试", exams.size());
    }
}
