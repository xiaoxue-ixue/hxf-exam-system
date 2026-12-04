import { get, put } from '@/utils/request.js'

/** 当前登录学生的个人信息 */
export function getProfile() {
    return get('/profile')
}

/** 修改姓名 */
export function updateProfile(data) {
    return put('/profile', data)
}

/** 修改密码（需要旧密码） */
export function changePassword(data) {
    return put('/profile/password', data)
}
