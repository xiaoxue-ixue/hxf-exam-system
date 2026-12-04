import request from '../utils/request'

// 当前登录用户的个人信息
export function getProfile() {
  return request.get('/profile')
}

// 修改姓名
export function updateProfile(data) {
  return request.put('/profile', data)
}

// 修改密码（需要旧密码）
export function changePassword(data) {
  return request.put('/profile/password', data)
}
