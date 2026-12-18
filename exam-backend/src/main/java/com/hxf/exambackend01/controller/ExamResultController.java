package com.hxf.exambackend01.controller;

import com.hxf.exambackend01.common.R;
import com.hxf.exambackend01.dto.ExamSubmitDTO;
import com.hxf.exambackend01.dto.GradeDTO;
import com.hxf.exambackend01.service.ExamResultService;
import com.hxf.exambackend01.service.ExamService;
import com.hxf.exambackend01.vo.AnswerDetailVO;
import com.hxf.exambackend01.vo.ExamStatisticsVO;
import com.hxf.exambackend01.vo.ExamVO;
import com.hxf.exambackend01.vo.MyResultVO;
import com.hxf.exambackend01.vo.StudentResultVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 交卷判分与成绩接口：学生交卷/查成绩，教师看成绩/阅卷/统计/导出。
 *
 * <p>路径里有两个长得很像的接口，注意单复数：</p>
 * <ul>
 *   <li>{@code GET /exam/{id}/result}：学生查自己这一场（单数）</li>
 *   <li>{@code GET /exam/{id}/results}：教师查全场（复数）</li>
 * </ul>
 */
@RestController
@RequestMapping("/exam")
public class ExamResultController {

    private final ExamResultService examResultService;
    private final ExamService examService;

    public ExamResultController(ExamResultService examResultService, ExamService examService) {
        this.examResultService = examResultService;
        this.examService = examService;
    }

    /** 学生交卷：客观题自动判分，主观题留待教师阅卷 */
    @PostMapping("/{id}/submit")
    @PreAuthorize("hasRole('STUDENT')")
    public R<Void> submit(@PathVariable Long id, @RequestBody ExamSubmitDTO dto) {
        examResultService.submit(id, dto);
        return R.success();
    }

    /** 学生查自己的成绩汇总（考试结束后） */
    @GetMapping("/{id}/result")
    @PreAuthorize("hasRole('STUDENT')")
    public R<MyResultVO> myResult(@PathVariable Long id) {
        return R.success(examResultService.myResult(id));
    }

    /** 学生查自己的逐题结果：得分、正确答案、解析 */
    @GetMapping("/{id}/my-detail")
    @PreAuthorize("hasRole('STUDENT')")
    public R<List<AnswerDetailVO>> myDetail(@PathVariable Long id) {
        return R.success(examResultService.myDetail(id));
    }

    /** 教师：整场成绩列表（只含已交卷的） */
    @GetMapping("/{id}/results")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public R<List<StudentResultVO>> results(@PathVariable Long id) {
        return R.success(examResultService.results(id));
    }

    /** 教师：某考生的逐题明细（含参考答案与解析） */
    @GetMapping("/{id}/results/{studentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public R<List<AnswerDetailVO>> answerDetail(@PathVariable Long id, @PathVariable Long studentId) {
        return R.success(examResultService.answerDetail(id, studentId));
    }

    /** 教师：给主观题打分（可分批提交） */
    @PutMapping("/{id}/results/{studentId}/grade")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public R<Void> grade(@PathVariable Long id, @PathVariable Long studentId, @RequestBody GradeDTO dto) {
        examResultService.grade(id, studentId, dto);
        return R.success();
    }

    /** 教师：统计指标 + 分数段 + 高频错题 */
    @GetMapping("/{id}/statistics")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public R<ExamStatisticsVO> statistics(@PathVariable Long id) {
        return R.success(examResultService.statistics(id));
    }

    /** 教师：导出成绩单（文件流，不包 R） */
    @GetMapping("/{id}/results/export")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public void export(@PathVariable Long id, HttpServletResponse response) throws IOException {
        ExamVO exam = examService.detail(id);
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = exam.getName() + "-成绩单";
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + encoded + ".xlsx");
        examResultService.export(id, response.getOutputStream());
    }
}
