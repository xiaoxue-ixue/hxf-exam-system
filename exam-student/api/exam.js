import { get, post } from '@/utils/request.js'

/**
 * 学生端考试相关接口。
 *
 * 与 PC 端（exam_front/src/api/*.js）是同一个思路：
 * 页面里不写接口路径，路径只在这里出现一次 ——
 * 后端改路径时只改这一处，页面代码不用动。
 */

/** 我的考试：老师分配给我、且已发布的考试（含待考 / 进行中 / 已结束） */
export function getMyExams() {
    return get('/exam/my')
}

/**
 * 开考：返回考试信息 + 题目列表（不含答案与解析），并记录开考时刻。
 *
 * 首次调用写入 exam_student.start_time，之后重复进入不会重置；
 * remainingSeconds 按「个人截止时刻」计算。
 */
export function startExam(examId) {
    return post('/exam/' + examId + '/start')
}

/**
 * 交卷：把整份答案一次性提交，客观题由后端自动判分。
 * switchCount 是答题过程中在本机累计的切屏次数，交卷时随答卷一起上报。
 */
export function submitExam(examId, answers, switchCount = 0) {
    return post('/exam/' + examId + '/submit', { answers, switchCount })
}

/** 我的成绩汇总（交卷且考试结束后才能看） */
export function getMyResult(examId) {
    return get('/exam/' + examId + '/result')
}

/** 我的逐题结果：得分、正确答案、解析 */
export function getMyDetail(examId) {
    return get('/exam/' + examId + '/my-detail')
}
