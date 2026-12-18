/**
 * 学生端全局配置。
 *
 * BASE_URL 是后端服务地址。三端（PC 管理端 / PC 教师端 / 学生端）连的是同一个后端。
 *
 * 注意不同平台的差异（第 10 周重点讲的一条）：
 *   - H5（浏览器）：localhost 指的是"我这台电脑"，所以写 http://localhost:8080 就能通；
 *   - 微信小程序模拟器：默认会校验合法域名，需在开发者工具里勾选"不校验合法域名"，
 *     或者写 http://localhost:8080 也能通；
 *   - 手机真机 / 真机预览：localhost 指的是"手机自己"，必须换成电脑的局域网 IP，
 *     例如 http://192.168.1.10:8080，且手机与电脑要在同一个 WiFi 下。
 */
// H5 本机运行时走 localhost；真机 / 小程序可通过 VITE_API_BASE 指定局域网地址。
export const BASE_URL = import.meta.env.VITE_API_BASE || 'http://127.0.0.1:8080'

/** 本地缓存用的 key（统一在这里定义，避免各处手写字符串写错） */
export const TOKEN_KEY = 'exam_student_token'
export const USER_KEY = 'exam_student_user'
