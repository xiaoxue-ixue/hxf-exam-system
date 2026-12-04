# ADR-002 鉴权方案：无状态 JWT + 统一异常响应

- 状态：已采纳（令牌吊销为待办）
- 日期：2026-11
- 决策人：开发者

## 背景

系统有三种角色（管理员 / 教师 / 学生），前后端分离部署，需要跨端复用同一套认证机制。
服务器不引入 Redis 等外部会话存储（见 ADR-001）。

## 决策

1. 登录成功后签发 JWT，载荷含 `userId`、`username`、`role`，有效期 24 小时。
2. 前端把 token 存 `localStorage`，请求拦截器统一加 `Authorization: Bearer <token>`。
3. 后端用 `JwtAuthenticationFilter` 解析 token 并写入 `SecurityContext`。
4. 未登录 / 无权访问返回统一 JSON 结构，不使用框架默认空白响应：
   - 401 `{"code":401,"message":"未登录或登录已过期","data":null}`
   - 403 `{"code":403,"message":"无权访问该资源","data":null}`

## 备选方案与不选原因

| 备选 | 优点 | 不选的原因 |
|---|---|---|
| Session + Cookie | 服务端可主动失效 | 前后端分离 + 移动端跨域场景下需处理 Cookie 同源策略，复杂度高于收益 |
| JWT + Redis 黑名单 | 支持即时吊销 | 需要 Redis（见 ADR-001） |
| OAuth2 / Spring Authorization Server | 标准、可扩展 | 对单课程项目过重，三周内难以讲透 |

## 后果

- 正向：后端无状态，水平扩展简单；跨端复用同一套 token 机制。
- 负向：**退出登录后旧 token 在有效期内仍可用**（清单 H-05 不通过）。
  整改方案：`sys_user` 增加 `token_version` 字段，签发时写入载荷，校验时与库中比对，
  改密 / 退出时版本号 +1。已登记为第 14 周整改项。
- 负向：当前只做「是否登录」校验，未做 `hasRole` 角色授权（清单 H-02 不通过），同样排入第 14 周。