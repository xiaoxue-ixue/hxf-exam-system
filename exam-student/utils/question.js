/**
 * 题型常量与选项工具。
 *
 * 题型编码与后端 question.type 完全一致：1 单选、2 多选、3 判断、4 填空、5 简答。
 * 学生端"看不到答案也可以看到题型"，因为答题页要按题型决定渲染成什么样子。
 */

/** 题型编码 -> 中文名 */
export const TYPE_NAMES = {
    1: '单选题',
    2: '多选题',
    3: '判断题',
    4: '填空题',
    5: '简答题'
}

/** 多选题的答案是多选（数组），其余是单选或文本 */
export function isMulti(type) {
    return type === 2
}

/**
 * 取一道题要显示的选项列表。
 *
 * - 单选 / 多选：后端 options 存的是 JSON 数组字符串，解析即可；
 * - 判断：后端 options 是空的（库里只存答案 A/B），所以在这里"造"出对/错两项 ——
 *   这与第 6 周"判断题的答案存 A/B、界面上显示对/错"的约定配套；
 * - 填空 / 简答：没有选项，返回空数组。
 */
export function getOptions(question) {
    if (question.type === 3) {
        return [
            { label: 'A', text: '对' },
            { label: 'B', text: '错' }
        ]
    }
    if (!question.options) {
        return []
    }
    try {
        const list = JSON.parse(question.options)
        return Array.isArray(list) ? list : []
    } catch (e) {
        return []
    }
}

/** 一道题的新答案初始值：多选用数组，其余用空字符串 */
export function emptyAnswer(type) {
    return isMulti(type) ? [] : ''
}
