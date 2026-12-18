package com.hxf.exambackend01.controller;

import com.hxf.exambackend01.common.R;
import com.hxf.exambackend01.common.AuditLog;
import com.hxf.exambackend01.entity.QuestionCategory;
import com.hxf.exambackend01.service.QuestionCategoryService;
import com.hxf.exambackend01.vo.CategoryVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 题目分类管理接口。
 *
 * <p>分类是题库的一部分：管理员与教师都能维护（类上的注解）；
 * 但删除只给管理员（方法上的注解覆盖类上的注解）——分类一删，挂在它下面的题目就会失去归属。</p>
 */
@RestController
@RequestMapping("/category")
@PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
public class QuestionCategoryController {

    private final QuestionCategoryService categoryService;

    public QuestionCategoryController(QuestionCategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /** 分类树 */
    @GetMapping("/tree")
    public R<List<CategoryVO>> tree() {
        return R.success(categoryService.getTree());
    }

    /** 新增分类 */
    @PostMapping
    @AuditLog(module = "题库分类", action = "新增分类")
    public R<Void> add(@RequestBody QuestionCategory category) {
        categoryService.save(category);
        return R.success();
    }

    /** 编辑分类 */
    @PutMapping
    @AuditLog(module = "题库分类", action = "编辑分类")
    public R<Void> update(@RequestBody QuestionCategory category) {
        categoryService.update(category);
        return R.success();
    }

    /** 删除分类（物理删除） */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @AuditLog(module = "题库分类", action = "删除分类")
    public R<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return R.success();
    }
}
