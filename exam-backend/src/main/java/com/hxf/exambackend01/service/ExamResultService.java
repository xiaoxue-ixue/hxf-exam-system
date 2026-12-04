package com.hxf.exambackend01.service;

import com.hxf.exambackend01.dto.ExamSubmitDTO;
import com.hxf.exambackend01.dto.GradeDTO;
import com.hxf.exambackend01.vo.AnswerDetailVO;
import com.hxf.exambackend01.vo.ExamStatisticsVO;
import com.hxf.exambackend01.vo.MyResultVO;
import com.hxf.exambackend01.vo.StudentResultVO;

import java.io.OutputStream;
import java.util.List;

/**
 * 交卷判分与成绩服务：学生交卷、成绩查询、教师阅卷、统计与导出。
 *
 * <p>与 {@link ExamService}（考试怎么安排）分开：这里管的是"考完之后"，
 * 数据以 answer_record、exam_result 为主。</p>
 */
public interface ExamResultService {

    /** 学生交卷：客观题自动判分，主观题留待教师阅卷 */
    void submit(Long examId, ExamSubmitDTO dto);

    /** 学生查看自己的成绩汇总 */
    MyResultVO myResult(Long examId);

    /** 学生查看自己的逐题结果（交卷且考试结束后才允许） */
    List<AnswerDetailVO> myDetail(Long examId);

    /** 教师查看整场成绩（只含已交卷的，按总分降序） */
    List<StudentResultVO> results(Long examId);

    /** 教师查看某个考生的逐题明细（含参考答案与解析） */
    List<AnswerDetailVO> answerDetail(Long examId, Long studentId);

    /** 教师阅卷：给主观题打分，可分批提交 */
    void grade(Long examId, Long studentId, GradeDTO dto);

    /** 教师统计：应考/交卷/待阅、平均最高最低、及格率、分数段、高频错题 */
    ExamStatisticsVO statistics(Long examId);

    /** 导出成绩单 xlsx */
    void export(Long examId, OutputStream out);
}
