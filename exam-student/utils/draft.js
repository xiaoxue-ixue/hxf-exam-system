/**
 * 答题草稿的本地存取（答案暂存）。
 *
 * 为什么暂存在本地，而不是提交给后端？
 * 因为"暂存"要解决的问题是"答到一半刷新页面 / 切到后台 / 误退出，答案还在"——
 * 这是本机的事，用本地存储就够。真正的交卷在第 12 周做，那时才把整份答案一次性提交。
 *
 * 用 uni.setStorageSync 而不是 localStorage，理由与 utils/auth.js 相同：
 * localStorage 只有 H5 端有，小程序和 App 端没有 window 对象。
 */

/** 草稿的存储 key：一场考试一份，互不干扰 */
function draftKey(examId) {
    return 'exam_draft_' + examId
}

/**
 * 读取某场考试的草稿。
 *
 * 没有草稿、或草稿结构不对时返回 null —— 调用方据此决定"要不要提示已恢复"。
 */
export function loadDraft(examId) {
    const draft = uni.getStorageSync(draftKey(examId))
    if (draft && draft.answers) {
        return draft
    }
    return null
}

/** 保存草稿：答案与标记一起存，并记下保存时刻 */
export function saveDraft(examId, answers, flags) {
    uni.setStorageSync(draftKey(examId), {
        answers: answers,
        flags: flags,
        savedAt: Date.now()
    })
}

/** 清除草稿（交卷成功后调用；本周还没有交卷，先把函数备好） */
export function clearDraft(examId) {
    uni.removeStorageSync(draftKey(examId))
}
