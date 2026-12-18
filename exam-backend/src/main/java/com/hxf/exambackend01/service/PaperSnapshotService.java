package com.hxf.exambackend01.service;

import com.hxf.exambackend01.entity.Exam;
import com.hxf.exambackend01.entity.ExamPaperSnapshot;
import com.hxf.exambackend01.vo.SnapshotQuestion;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface PaperSnapshotService {

    /** 从当前试卷重新生成并保存快照。 */
    ExamPaperSnapshot createOrRefresh(Exam exam);

    /** 读取快照；不存在时按当前试卷生成（用于历史考试补回填）。 */
    ExamPaperSnapshot getOrCreate(Exam exam);

    /** 解析快照题目 JSON。 */
    List<SnapshotQuestion> parseQuestions(ExamPaperSnapshot snapshot);

    void deleteByExamId(Long examId);

    /** 批量查询考试对应的快照时间，供考试列表展示「已冻结/未冻结」。 */
    Map<Long, LocalDateTime> snapshotTimes(Collection<Long> examIds);
}
