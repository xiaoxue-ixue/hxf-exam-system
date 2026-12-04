package com.hxf.exambackend01.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hxf.exambackend01.dto.PaperQueryDTO;
import com.hxf.exambackend01.dto.PaperSaveDTO;
import com.hxf.exambackend01.dto.RandomPaperDTO;
import com.hxf.exambackend01.vo.PaperDetailVO;
import com.hxf.exambackend01.vo.PaperQuestionVO;
import com.hxf.exambackend01.vo.PaperVO;

import java.util.List;

/**
 * 试卷服务：CRUD（含事务）+ 随机组卷。
 */
public interface PaperService {

    /** 分页查询（含题目数、创建人） */
    Page<PaperVO> page(PaperQueryDTO query);

    /** 详情（含完整题目列表，用于预览与编辑回填） */
    PaperDetailVO detail(Long id);

    /** 新增试卷（一次写 paper + paper_question） */
    void save(PaperSaveDTO dto);

    /** 编辑试卷（全量替换题目列表） */
    void update(PaperSaveDTO dto);

    /** 删除试卷（逻辑删除 + 关联物理删除） */
    void delete(Long id);

    /** 随机组卷：只返回抽中的题目，不入库 */
    List<PaperQuestionVO> random(RandomPaperDTO dto);
}
