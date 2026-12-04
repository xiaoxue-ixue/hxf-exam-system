import request from '../utils/request'
import { downloadFile } from '../utils/download'

// 考试管理（5 个）
export function pageExams(params) {
  return request.get('/exam/page', { params })
}

export function getExamDetail(id) {
  return request.get(`/exam/${id}`)
}

export function addExam(data) {
  return request.post('/exam', data)
}

export function updateExam(data) {
  return request.put('/exam', data)
}

export function deleteExam(id) {
  return request.delete(`/exam/${id}`)
}

// 状态流转（2 个）：要改的东西全在 URL 里，没有 body
export function publishExam(id) {
  return request.put(`/exam/${id}/publish`)
}

export function unpublishExam(id) {
  return request.put(`/exam/${id}/unpublish`)
}

// 考生分配（4 个）
export function listExamStudents(examId) {
  return request.get(`/exam/${examId}/students`)
}

export function saveExamStudents(examId, data) {
  return request.put(`/exam/${examId}/students`, data)
}

export function removeExamStudent(examId, studentId) {
  return request.delete(`/exam/${examId}/students/${studentId}`)
}

// 全部学生用户（分配时用：查角色为 STUDENT 的用户）
export function pageStudents(params) {
  return request.get('/exam/students', { params })
}

// ---------------- 成绩管理 ----------------
// 某场考试的成绩列表（教师看全场；只含已交卷的考生）
export function getExamResults(examId) {
  return request.get(`/exam/${examId}/results`)
}

// 某考生的逐题明细（含参考答案与解析，供阅卷）
export function getAnswerDetail(examId, studentId) {
  return request.get(`/exam/${examId}/results/${studentId}`)
}

// 阅卷：提交主观题给分（body: { items: [{ questionId, score }] }）
export function gradeAnswers(examId, studentId, data) {
  return request.put(`/exam/${examId}/results/${studentId}/grade`, data)
}

// 统计：平均分 / 最高最低 / 及格率 / 分数段 / 高频错题
export function getExamStatistics(examId) {
  return request.get(`/exam/${examId}/statistics`)
}

// 导出成绩单（Excel 下载：后端返回文件流，不走统一响应拦截器）
export function exportExamResults(examId, examName) {
  return downloadFile(`/exam/${examId}/results/export`, null, `${examName}-成绩单.xlsx`)
}