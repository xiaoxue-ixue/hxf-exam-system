import { get, post } from '@/utils/request.js'

/** 图形验证码：{ captchaId, image, expireSeconds } */
export function getCaptcha() {
    return get('/auth/captcha')
}

/** 登录：账号 + 密码 + 图形验证码 */
export function login(data) {
    return post('/auth/login', data)
}
