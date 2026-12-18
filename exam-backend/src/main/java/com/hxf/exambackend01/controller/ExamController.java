package com.hxf.exambackend01.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hxf.exambackend01.common.AuditLog;
import com.hxf.exambackend01.common.R;
import com.hxf.exambackend01.dto.ExamQueryDTO;
import com.hxf.exambackend01.dto.ExamSaveDTO;
import com.hxf.exambackend01.dto.ExamStudentDTO;
import com.hxf.exambackend01.service.ExamService;
import com.hxf.exambackend01.vo.ExamPaperVO;
import com.hxf.exambackend01.vo.ExamStudentVO;
import com.hxf.exambackend01.vo.ExamVO;
import com.hxf.exambackend01.vo.MyExamVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 考试管理接口：11 个（CRUD 5 + 状态流转 2 + 考生分配 4）。
 *
 * <p>同一个 /exam 前缀下混着两类角色：教师侧考试管理与学生侧答题、成绩接口，
 * 所以 @PreAuthorize 只能逐方法标注，不能写在类上（否则会把学生端一起关掉）。</p>
 */
@RestController
@RequestMapping("/exam")
public class ExamController {

    private final ExamService examService;

    public ExamController(ExamService examService) {
        this.examService = examService;
    }

    /** 分页查询考试列表 */
    @GetMapping("/page")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public R<Page<ExamVO>> page(ExamQueryDTO query) {
        return R.success(examService.page(query));
    }

    /** 全部学生用户（供分配时选择）；字面量路径优先于 /{id}，不会冲突 */
    @GetMapping("/students")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public R<List<ExamStudentVO>> allStudents() {
        return R.success(examService.listAllStudents());
    }

    /** 「我的考试」：当前登录学生被分配的考试（学生端首页 / 考试列表用） */
    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public R<List<MyExamVO>> myExams() {
        return R.success(examService.myExams());
    }

    /**
     * 开考：返回学生视角的考试与题目（不含答案），并记录开考时刻。
     *
     * 首次进入写入 exam_student.start_time；重复进入不会重置，剩余时间接着走。
     */
    @PostMapping("/{id}/start")
    @PreAuthorize("hasRole('STUDENT')")
    public R<ExamPaperVO> start(@PathVariable Long id) {
        return R.success(examService.start(id));
    }

    /** 考试详情 */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public R<ExamVO> detail(@PathVariable Long id) {
        return R.success(examService.detail(id));
    }

    /** 新增考试 */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @AuditLog(module = "考试管理", action = "新增考试")
    public R<Void> add(@RequestBody ExamSaveDTO dto) {
        examService.save(dto);
        return R.success();
    }

    /** 编辑考试 */
    @PutMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @AuditLog(module = "考试管理", action = "编辑考试")
    public R<Void> update(@RequestBody ExamSaveDTO dto) {
        examService.update(dto);
        return R.success();
    }

    /** 删除考试（连带清掉考生关联） */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @AuditLog(module = "考试管理", action = "删除考试")
    public R<Void> delete(@PathVariable Long id) {
        examService.delete(id);
        return R.success();
    }

    /** 发布 */
    @PutMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @AuditLog(module = "考试管理", action = "发布考试")
    public R<Void> publish(@PathVariable Long id) {
        examService.publish(id);
        return R.success();
    }

    /** 撤销发布 */
    @PutMapping("/{id}/unpublish")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @AuditLog(module = "考试管理", action = "撤销发布")
    public R<Void> unpublish(@PathVariable Long id) {
        examService.unpublish(id);
        return R.success();
    }

    /** 查询某场考试的考生 */
    @GetMapping("/{id}/students")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public R<List<ExamStudentVO>> listStudents(@PathVariable Long id) {
        return R.success(examService.listStudents(id));
    }

    /** 全量替换考生 */
    @PutMapping("/{id}/students")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @AuditLog(module = "考试管理", action = "分配考生")
    public R<Void> saveStudents(@PathVariable Long id, @RequestBody ExamStudentDTO dto) {
        examService.saveStudents(id, dto);
        return R.success();
    }

    /** 移除单个考生 */
    @DeleteMapping("/{examId}/students/{studentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @AuditLog(module = "考试管理", action = "移除考生")
    public R<Void> removeStudent(@PathVariable Long examId, @PathVariable Long studentId) {
        examService.removeStudent(examId, studentId);
        return R.success();
    }
}
