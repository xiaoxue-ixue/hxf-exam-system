import { BASE_URL } from './config.js'
import { getToken, clearAuth } from './auth.js'

/**
 * 统一请求封装。
 *
 * 它做三件事：
 *   1. 把 uni.request 的「回调式」API 包成 Promise，这样页面里就能写 await；
 *   2. 自动带上 Authorization: Bearer <token>；
 *   3. 把后端统一返回结构 { code, message, data } 拆开 —— 成功直接给 data，
 *      失败统一 toast 并 reject。
 *
 * 与 PC 端（exam_front/src/utils/request.js）的思路完全一致：
 * PC 端用的是 axios 拦截器，小程序 / App 端没有 axios，所以这里用 uni.request 手写一遍。
 */
export default function request(options) {
    return new Promise((resolve, reject) => {
        uni.request({
            url: BASE_URL + options.url,
            method: options.method || 'GET',
            data: options.data || {},
            timeout: 10000,
            header: buildHeader(),
            success: (res) => {
                // 第一步：先看 HTTP 状态码。
                // 401/403 说明"没带 token / token 无效 / 没权限"，
                // 这时后端返回的是空响应体，不能按业务结构去解析，必须先处理掉。
                if (res.statusCode === 401 || res.statusCode === 403) {
                    handleUnauthorized()
                    reject(new Error('登录状态已失效'))
                    return
                }
                // 第二步：再看业务状态码。后端约定 code === 200 为成功。
                const body = res.data
                if (body && body.code === 200) {
                    resolve(body.data)
                    return
                }
                const message = (body && body.message) || `请求失败（HTTP ${res.statusCode}）`
                uni.showToast({ title: message, icon: 'none' })
                reject(new Error(message))
            },
            fail: (err) => {
                // 走到这里说明请求根本没发出去：域名不对、后端没启动、手机不在同一网络等。
                uni.showToast({ title: '网络异常，请确认后端已启动', icon: 'none' })
                reject(err)
            }
        })
    })
}

/** 组装请求头：有 token 就带上 */
function buildHeader() {
    const header = { 'Content-Type': 'application/json' }
    const token = getToken()
    if (token) {
        header.Authorization = 'Bearer ' + token
    }
    return header
}

/** token 失效的统一处理：清本地缓存 → 提示 → 回登录页 */
function handleUnauthorized() {
    clearAuth()
    uni.showToast({ title: '登录已失效，请重新登录', icon: 'none' })
    setTimeout(() => {
        uni.reLaunch({ url: '/pages/login/login' })
    }, 800)
}

/** GET 简写 */
export function get(url, data) {
    return request({ url, method: 'GET', data })
}

/** POST 简写 */
export function post(url, data) {
    return request({ url, method: 'POST', data })
}

/** PUT 简写 */
export function put(url, data) {
    return request({ url, method: 'PUT', data })
}
