package com.hxf.exambackend01.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hxf.exambackend01.dto.ExamQueryDTO;
import com.hxf.exambackend01.dto.ExamSaveDTO;
import com.hxf.exambackend01.dto.ExamStudentDTO;
import com.hxf.exambackend01.vo.ExamPaperVO;
import com.hxf.exambackend01.vo.ExamStudentVO;
import com.hxf.exambackend01.vo.ExamVO;
import com.hxf.exambackend01.vo.MyExamVO;

import java.util.List;

/**
 * 考试服务：CRUD + 发布/撤销 + 考生分配，以及学生视角的「我的考试」与答题数据。
 */
public interface ExamService {

    /** 分页查询考试列表 */
    Page<ExamVO> page(ExamQueryDTO query);

    /** 考试详情 */
    ExamVO detail(Long id);

    /** 新增考试（status 固定 0，creator 取当前登录用户） */
    void save(ExamSaveDTO dto);

    /** 编辑考试（不动 status / creatorId） */
    void update(ExamSaveDTO dto);

    /** 删除考试（连带清掉考生关联） */
    void delete(Long id);

    /** 发布：要求已分配 ≥ 1 名考生 */
    void publish(Long id);

    /** 撤销发布：已开始不能撤销 */
    void unpublish(Long id);

    /** 查询某场考试的考生 */
    List<ExamStudentVO> listStudents(Long examId);

    /** 全量替换考生名单 */
    void saveStudents(Long examId, ExamStudentDTO dto);

    /** 移除单个考生（幂等） */
    void removeStudent(Long examId, Long studentId);

    /** 查询全部学生用户（供分配时选择） */
    List<ExamStudentVO> listAllStudents();

    /** 「我的考试」：当前登录学生被分配的考试列表（学生视角，只含已发布的） */
    List<MyExamVO> myExams();

    /**
     * 开考：学生视角的考试与题目（不含答案），首次进入写入开考时刻。
     * 校验不通过直接抛业务异常。
     */
    ExamPaperVO start(Long examId);
}