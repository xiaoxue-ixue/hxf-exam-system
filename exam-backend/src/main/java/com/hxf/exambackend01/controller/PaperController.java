package com.hxf.exambackend01.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hxf.exambackend01.common.AuditLog;
import com.hxf.exambackend01.common.R;
import com.hxf.exambackend01.dto.PaperQueryDTO;
import com.hxf.exambackend01.dto.PaperSaveDTO;
import com.hxf.exambackend01.dto.RandomPaperDTO;
import com.hxf.exambackend01.service.PaperService;
import com.hxf.exambackend01.vo.PaperDetailVO;
import com.hxf.exambackend01.vo.PaperQuestionVO;
import com.hxf.exambackend01.vo.PaperVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 试卷管理接口：6 个（前 5 个改库，最后 1 个只读不写）。
 *
 * <p>管理员与教师都能组卷（类上的注解）；删除试卷会连带删掉试卷与题目的关联、
 * 影响历史考试的成绩统计，所以收紧到管理员。</p>
 */
@RestController
@RequestMapping("/paper")
@PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
public class PaperController {

    private final PaperService paperService;

    public PaperController(PaperService paperService) {
        this.paperService = paperService;
    }

    /** 分页查询试卷列表 */
    @GetMapping("/page")
    public R<Page<PaperVO>> page(PaperQueryDTO query) {
        return R.success(paperService.page(query));
    }

    /** 试卷详情（含题目列表，用于预览 / 编辑回填） */
    @GetMapping("/{id}")
    public R<PaperDetailVO> detail(@PathVariable Long id) {
        return R.success(paperService.detail(id));
    }

    /** 新增试卷（body 里带题目列表） */
    @PostMapping
    @AuditLog(module = "试卷管理", action = "新增试卷")
    public R<Void> add(@RequestBody PaperSaveDTO dto) {
        paperService.save(dto);
        return R.success();
    }

    /** 编辑试卷（全量替换题目列表） */
    @PutMapping
    @AuditLog(module = "试卷管理", action = "编辑试卷")
    public R<Void> update(@RequestBody PaperSaveDTO dto) {
        paperService.update(dto);
        return R.success();
    }

    /** 删除试卷（连带清掉关联） */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @AuditLog(module = "试卷管理", action = "删除试卷")
    public R<Void> delete(@PathVariable Long id) {
        paperService.delete(id);
        return R.success();
    }

    /** 随机组卷（只返回抽中的题目，不入库） */
    @PostMapping("/random")
    @AuditLog(module = "试卷管理", action = "随机组卷")
    public R<List<PaperQuestionVO>> random(@RequestBody RandomPaperDTO dto) {
        return R.success(paperService.random(dto));
    }
}
