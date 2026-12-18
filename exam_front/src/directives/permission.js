import { hasRole } from '../utils/permission.js'

/**
 * 按钮级权限指令：v-permission="'ADMIN'" 或 v-permission="['ADMIN','TEACHER']"。
 *
 * 权限不足时把元素从 DOM 中移除（而不是禁用），因为不该出现的入口、
 * 对没有权限的角色来说根本不应该看到。后端仍有 @PreAuthorize 兜底。
 */
export default {
  mounted(el, binding) {
    if (binding.value && !hasRole(binding.value)) {
      el.parentNode?.removeChild(el)
    }
  },
}
