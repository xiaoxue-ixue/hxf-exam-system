# 部署说明

## 构建

```bash
cd exam-backend
mvn clean package          # 生成 target/exam-backend.jar
cd ../exam_front
npm run build              # 生成 dist/
```

学生端 H5（需要 Node 18+ 和 `npm install`）：

```bash
cd exam-student
npm run build:h5           # 生成 dist/build/h5/
```

部署前把学生端构建时的接口地址指向 Nginx 的 `/api`，例如在 `exam-student/.env.production` 写入：

```
VITE_API_BASE=/api
```

## 服务器目录

```text
/opt/exam/
├── exam-backend.jar
├── config/application-prod.yml
├── logs/
├── web/                  # exam_front/dist 内容
└── student-h5/           # exam-student H5 构建产物
```

把 `deploy/config/application-prod.yml` 放到 `/opt/exam/config/`，从 `deploy/` 复制启动脚本，
并将 `exam-backend/target/exam-backend.jar` 复制为 `/opt/exam/exam-backend.jar`。

## 数据库账号

生产配置默认使用 `DB_USERNAME=exam`。首次部署可创建应用账号，或通过环境变量覆盖账号：

```sql
CREATE USER 'exam'@'localhost' IDENTIFIED BY '<强口令>';
GRANT SELECT, INSERT, UPDATE, DELETE ON hxf_exam.* TO 'exam'@'localhost';
```

本地验证时若临时使用 root 账号，启动前设置 `DB_USERNAME=root` 即可。

## 启动

Linux（设置对应的环境变量后执行）：

```bash
export EXAM_DB_PASSWORD='数据库口令'
export EXAM_JWT_SECRET='至少 32 字节的随机串'
./start-backend.sh
```

Windows 本地验证可运行 `start-backend.cmd`（同样需要先设置上述环境变量）。

启动成功后用以下地址检查：

```text
GET /hello              返回 code=200
GET /auth/captcha       返回 captchaId 与 base64 图片
```

最后登录管理员 / 教师 / 学生账号，完整走一遍“建考试 → 分配考生 → 学生答题 → 交卷 → 阅卷 → 统计”的流程。

## Nginx

将 `deploy/nginx/exam.conf` 放到 Nginx 的 `conf.d/`（或 `sites-enabled/`）后执行：

```bash
nginx -t
nginx -s reload
```

配置中三处关键点：

1. `try_files $uri $uri/ /index.html;` 解决 Vue history 路由刷新 404；
2. `proxy_pass http://127.0.0.1:8080/;` 末尾的 `/` 去掉 `/api` 前缀；
3. `client_max_body_size 10m;` 与后端的上传上限保持一致。
