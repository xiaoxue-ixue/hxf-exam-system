import axios from 'axios'

/**
 * 通用文件下载：用原生 axios 请求二进制流，再通过 <a> 标签触发浏览器下载。
 *
 * 为什么不能走 utils/request.js？
 * request.js 的响应拦截器会把响应当成 `{code, message, data}` 解析，
 * 而导出接口直接返回文件流（xlsx 的字节），解析必然失败 —— 所以这类接口必须绕开拦截器。
 *
 * 为什么放在公共文件里？
 * 第 7 周题库导出时这段代码是 api/question.js 的私有函数，第 13 周成绩导出也要用；
 * 同一个函数在第二个地方出现时就该抽出来，否则将来改下载逻辑要改两处。
 */
export async function downloadFile(url, params, filename) {
  const res = await axios.get('/api' + url, {
    params,
    responseType: 'blob',
    headers: { Authorization: `Bearer ${localStorage.getItem('token')}` },
  })
  const blob = new Blob([res.data])
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = filename
  link.click()
  URL.revokeObjectURL(link.href)
}