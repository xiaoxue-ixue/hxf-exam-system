/**
 * 时间展示工具。
 *
 * 后端用 LocalDateTime 收发时间，JSON 里形如 "2026-10-17T10:32:34"。
 * 学生端要显示成 "2026-10-17 10:32"，做法是字符串替换，不要走 Date：
 * new Date("2026-10-17T10:32:34") 会按本地时区解析（这一条本身是对的），
 * 但一旦用 toLocaleString() 之类去格式化，就会被时区再转换一次，
 * 而 PC 端第 9 周那次"考试时间整体偏 8 小时"的缺陷，根因正是"时间字符串经过了 Date"。
 */

/** "2026-10-17T10:32:34" -> "2026-10-17 10:32" */
export function formatDateTime(value) {
    if (!value) return '-'
    return String(value).replace('T', ' ').substring(0, 16)
}

/** "2026-10-17T10:32:34" -> "10-17 10:32"（列表里空间紧张时用短格式） */
export function formatShort(value) {
    if (!value) return '-'
    return String(value).replace('T', ' ').substring(5, 16)
}

/** 秒数 -> "59:30" / "01:02:03" */
export function formatDuration(seconds) {
    const s = Math.max(0, Math.floor(seconds || 0))
    const h = Math.floor(s / 3600)
    const m = Math.floor((s % 3600) / 60)
    const sec = s % 60
    const pad = (n) => (n < 10 ? '0' + n : '' + n)
    return h > 0 ? pad(h) + ':' + pad(m) + ':' + pad(sec) : pad(m) + ':' + pad(sec)
}
