/**
 * 题型 / 难度的前端唯一字典。
 *
 * 后端类型存整数，前端表单使用字符串枚举；两个页面共用这一份，
 * 修改文案或增加标签颜色时只改这里。
 */
export const TYPE_INT_TO_STR = { 1: 'SINGLE', 2: 'MULTI', 3: 'JUDGE', 4: 'FILL', 5: 'SHORT' }

export const typeNameMap = { 1: '单选题', 2: '多选题', 3: '判断题', 4: '填空题', 5: '简答题' }

export const typeTagMap = { 1: 'primary', 2: 'warning', 3: 'success', 4: 'danger', 5: 'info' }

export const typeOptions = [
  { label: '单选题', value: 'SINGLE' },
  { label: '多选题', value: 'MULTI' },
  { label: '判断题', value: 'JUDGE' },
  { label: '填空题', value: 'FILL' },
  { label: '简答题', value: 'SHORT' },
]

export const difficultyMap = { 1: '简单', 2: '中等', 3: '困难' }

export const diffTagMap = { 1: 'success', 2: 'warning', 3: 'danger' }

export const difficultyOptions = [
  { label: '简单', value: 1 },
  { label: '中等', value: 2 },
  { label: '困难', value: 3 },
]
