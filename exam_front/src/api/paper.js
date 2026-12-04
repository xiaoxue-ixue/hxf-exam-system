import request from '../utils/request'

// 试卷管理：6 个接口全部返回 JSON，由拦截器统一解包
export function pagePapers(params) {
  return request.get('/paper/page', { params })
}

export function getPaperDetail(id) {
  return request.get(`/paper/${id}`)
}

export function addPaper(data) {
  return request.post('/paper', data)
}

export function updatePaper(data) {
  return request.put('/paper', data)
}

export function deletePaper(id) {
  return request.delete(`/paper/${id}`)
}

// 随机组卷（返回抽取到的题目列表，不直接入库）
export function randomPaper(data) {
  return request.post('/paper/random', data)
}
