/**
 * 学生端全局配置。
 *
 * BASE_URL 是后端服务地址。三端（PC 管理端 / PC 教师端 / 学生端）连的是同一个后端。
 *
 * 默认用“当前页面所在的主机”+ 8080 作为后端地址：
 *   - PC 上打开 http://127.0.0.1:5175，后端就是 http://127.0.0.1:8080；
 *   - 手机/MuMu 打开 http://192.168.x.x:5175，后端自动变成 http://192.168.x.x:8080。
 * 如果后端地址不固定，例如部署到域名或 Nginx 反向代理，可设置 VITE_API_BASE 覆盖。
 */
const pageHost = typeof window !== 'undefined' && window.location
  ? window.location.hostname
  : ''

export const BASE_URL = import.meta.env.VITE_API_BASE
  || (pageHost ? `http://${pageHost}:8080` : 'http://127.0.0.1:8080')

/** 本地缓存用的 key（统一在这里定义，避免各处手写字符串写错） */
export const TOKEN_KEY = 'exam_student_token'
export const USER_KEY = 'exam_student_user'
