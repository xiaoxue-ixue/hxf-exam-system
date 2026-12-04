import { TOKEN_KEY, USER_KEY } from './config.js'

/**
 * 登录态存取。
 *
 * 为什么不直接用 localStorage？
 * 因为 localStorage 只有 H5 端才有，小程序和 App 端没有 window 对象。
 * uni.setStorageSync / uni.getStorageSync 是 uni-app 封装的跨端本地存储 API，
 * 三端（H5 / 小程序 / App）行为一致 —— 这是写 uni-app 的一条基本纪律：
 * 凡是能用 uni.xxx 的，就不要用 window.xxx。
 */

/** 读取 token，没有则返回空字符串 */
export function getToken() {
    return uni.getStorageSync(TOKEN_KEY) || ''
}

/** 保存 token */
export function setToken(token) {
    uni.setStorageSync(TOKEN_KEY, token)
}

/** 读取登录时保存的用户信息（对象），没有则返回 null */
export function getUser() {
    return uni.getStorageSync(USER_KEY) || null
}

/** 保存用户信息（对象） */
export function setUser(user) {
    uni.setStorageSync(USER_KEY, user)
}

/** 清空登录态（退出登录、token 失效时调用） */
export function clearAuth() {
    uni.removeStorageSync(TOKEN_KEY)
    uni.removeStorageSync(USER_KEY)
}

/**
 * 页面级登录守卫：每个需要登录的页面在 onShow 里调用。
 * 返回 true 表示"已登录，继续"，返回 false 表示"已跳走，本页不要再执行后续逻辑"。
 * 用法：
 *   onShow(() => {
 *     if (!requireLogin()) return
 *     // ... 正常逻辑
 *   })
 */
export function requireLogin() {
    if (getToken()) {
        return true
    }
    uni.reLaunch({ url: '/pages/login/login' })
    return false
}
