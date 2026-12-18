/**
 * 角色判断工具。
 *
 * 菜单过滤、路由守卫、按钮指令三处都从这里取角色，避免各写一遍
 * JSON.parse(localStorage.getItem('userInfo'))。
 */
export function currentRole() {
  try {
    return JSON.parse(localStorage.getItem('userInfo') || 'null')?.role || ''
  } catch (e) {
    return ''
  }
}

/** 传入单个角色或角色数组，判断当前账号是否命中 */
export function hasRole(roles) {
  const role = currentRole()
  if (!role || !roles) return false
  const list = Array.isArray(roles) ? roles : [roles]
  return list.includes(role)
}

/** PC 管理端只面向管理员和教师；学生使用学生端 */
export function isPcRole(role = currentRole()) {
  return role === 'ADMIN' || role === 'TEACHER'
}

/** 登录后的默认落地页：管理员进用户管理，教师进考试管理 */
export function landingPath() {
  return currentRole() === 'TEACHER' ? '/home/exam' : '/home/user'
}
