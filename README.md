# 在线考试系统（exam）

软件工程综合实践项目。当前已完成**第 14~16 周的安全加固、测试与部署交付**：管理端、后端、学生端三端主流程打通，并补齐了角色级接口鉴权、图形验证码、切屏上报、教师端角色菜单、学生端首页与错题解析、操作日志、试卷快照、阅卷“保存并批下一份”和 Nginx 反向代理验证。后端 40 个测试全部通过，接口回归 21 项全部通过。

## 技术栈

| 层 | 选型 |
|---|---|
| 框架 | Spring Boot 3.2.5 |
| JDK | Java 17 |
| 持久层 | MyBatis-Plus 3.5.7（`mybatis-plus-spring-boot3-starter`） |
| 数据库 | MySQL 8.x |
| 构建 | Maven（含 wrapper） |
| 工具 | Lombok |

## 目录结构

```
project_01/
├── exam-backend/             后端服务（Spring Boot 3 + MyBatis-Plus）
│   ├── sql/                  schema.sql、seed-week11.sql 等脚本（手动执行）
│   └── src/main/java/com/hxf/exambackend01/
│       ├── common/           统一响应体、业务异常
│       ├── config/           安全、分页、跨域等配置
│       ├── controller/       HTTP 接口层
│       ├── service/impl/     业务逻辑层
│       ├── mapper/           MyBatis-Plus Mapper
│       ├── aspect/           操作日志 AOP 切面
│       ├── entity/           数据库实体（13 张表）
│       ├── dto/ vo/          请求 / 响应对象
│       └── util/             JWT 等工具类
├── exam_front/               管理端（Vue 3 + Element Plus + Vite）
├── exam-student/             学生端（Uniapp，H5 / 小程序）
└── deploy/                   生产配置、启动脚本与 Nginx 配置
```

## 快速开始

1. **建库**

   在 MySQL 客户端执行 `exam-backend/sql/schema.sql`。脚本会创建 `hxf_exam` 库、13 张表，并写入 `sys_role` 基础角色与 `admin` 账号。

   > 脚本含 `DROP TABLE IF EXISTS`，**请勿**放进 `src/main/resources/`，否则 Spring Boot 启动时会自动执行并清空数据。

   已有旧库请按需执行 `sql/upgrade-week14.sql`（切屏次数字段）和 `sql/upgrade-week14-gaps.sql`（操作日志、试卷快照两张表）。

2. **配置本地口令**

   数据库口令与 JWT 密钥不写入仓库，也不打进 jar。复制样例并填入本地值：

   ```bash
   cd exam-backend
   copy config\application-local.yml.example config\application-local.yml
   ```

   `config/application-local.yml` 已被 `.gitignore` 忽略；也可改用环境变量 `DB_PASSWORD` / `JWT_SECRET`。

3. **启动**

   ```bash
   cd exam-backend
   ./mvnw spring-boot:run
   ```

   访问 `http://localhost:8080/hello` 应返回「Hello, 在线考试系统后端启动成功!」。

4. **跑测试**

   ```bash
   cd exam-backend
   ./mvnw test
   ```

   - 共 40 个用例：`AnswerJudgeTest`（判分口径）、`QuestionDictTest`（题型字典）、`ExamRuleTest`（切屏阈值）、`CaptchaServiceImplTest`（验证码）、`SecurityUtilTest`、`AuthServiceImplTest` 等 36 个纯单元测试。
   - 4 个集成测试：`ExamBackend01ApplicationTests`、`SysUserMapperTest`、`MyBatisPlusSmokeTest`，验证 Spring 容器、Mapper 与数据源。

## 数据模型

13 张表：`sys_user` / `sys_role` / `sys_user_role`（权限）、`question` / `question_category`（题库）、`paper` / `paper_question`（试卷）、`exam` / `exam_student`（考试）、`answer_record` / `exam_result`（答题与成绩）、`operation_log`（操作日志）、`exam_paper_snapshot`（试卷快照）。

已知待处理：`@TableLogic` 逻辑删除目前只覆盖 `sys_user` / `paper` / `question` 三张表，其余 10 张无 `deleted` 字段，删除策略需统一。

## 进度

- [x] 第 1~7 周：数据库、骨架、鉴权、用户管理、题库、Excel 导入导出
- [x] 第 8~9 周：试卷组卷、考试发布与考生分配
- [x] 第 10~11 周：学生端登录、考试列表、在线答题（验收 U1~U14 全过）
- [x] 第 12 周：交卷自动判分、成绩与解析、教师阅卷、统计导出、发布撤销、个人信息
- [x] 第 12 周文档：设计说明、界面原型、交互规则 R41~R46、缺口 G1~G8、验收记录 U1~U14
- [x] 第 13 周：成绩统计与图表、成绩单导出
- [x] 第 14 周：角色级接口鉴权、图形验证码、切屏上报与违规判定、教师/学生端收口
- [x] 第 15 周：QuestionDict 题型字典收口、40 个后端测试、PC 端与学生端构建
- [x] 第 16 周：外置配置、启动自检、部署脚本与 Nginx 配置
- [x] 第 16 周补完：操作日志（AOP 审计）、试卷快照、阅卷“保存并批下一份”（两份待阅卷数据连续批改验证）、Nginx 1.30.8 本机反向代理验证
- [ ] 后续可改进：统计查询分页/聚合性能优化（G3）、操作日志导出等

## 部署

生产配置、启动脚本和 Nginx 站点配置见 `deploy/`，说明见 [deploy/README.md](deploy/README.md)。本机已用 Nginx 1.30.8 Windows 便携版完成 `nginx -t` 与等价反向代理验证。本地口令配置位于 `exam-backend/config/application-local.yml`，不会被打包进 jar。