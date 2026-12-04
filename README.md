# 在线考试系统（exam）

软件工程综合实践项目。当前已完成**第 13 周代码**：管理端、后端、学生端三端主流程打通，交卷自动判分、成绩查询与解析、教师阅卷、成绩统计与图表、导出、发布撤销、个人信息均已实现。逐周课程文档见 `docs/`，进度见 [AGENTS.md](AGENTS.md)。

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
├── docs/                     需求与课程文档（PDF）
├── exam-backend/             后端服务（Spring Boot 3 + MyBatis-Plus）
│   ├── sql/                  schema.sql、seed-week11.sql 等脚本（手动执行）
│   └── src/main/java/com/hxf/exambackend01/
│       ├── common/           统一响应体、业务异常
│       ├── config/           安全、分页、跨域等配置
│       ├── controller/       HTTP 接口层
│       ├── service/impl/     业务逻辑层
│       ├── mapper/           MyBatis-Plus Mapper
│       ├── entity/           数据库实体（11 张表）
│       ├── dto/ vo/          请求 / 响应对象
│       └── util/             JWT 等工具类
├── exam_front/               管理端（Vue 3 + Element Plus + Vite）
└── exam-student/             学生端（Uniapp，H5 / 小程序）
```

## 快速开始

1. **建库**

   在 MySQL 客户端执行 `exam-backend/sql/schema.sql`。脚本会创建 `hxf_exam` 库、11 张表，并写入 `sys_role` 基础角色与 `admin` 账号。

   > 脚本含 `DROP TABLE IF EXISTS`，**请勿**放进 `src/main/resources/`，否则 Spring Boot 启动时会自动执行并清空数据。

2. **配置本地口令**

   数据库口令与 JWT 密钥不写入仓库。复制样例并填入本地值：

   ```bash
   cd exam-backend/src/main/resources
   copy application-local.yml.example application-local.yml
   ```

   `application-local.yml` 已被 `.gitignore` 忽略；也可改用环境变量 `DB_PASSWORD` / `JWT_SECRET`。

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

   - `AnswerJudgeTest`：判分口径单元测试（7 项），不依赖数据库，可直接运行。
   - `MyBatisPlusSmokeTest`：验证数据源连通、Mapper 扫描、`@TableLogic` 逻辑删除，依赖第 1 步的库已建好。
   - `ExamBackend01ApplicationTests`：上下文加载冒烟。

## 数据模型

11 张表：`sys_user` / `sys_role` / `sys_user_role`（权限）、`question` / `question_category`（题库）、`paper` / `paper_question`（试卷）、`exam` / `exam_student`（考试）、`answer_record` / `exam_result`（答题与成绩）。

已知待处理：`@TableLogic` 逻辑删除目前只覆盖 `sys_user` / `paper` / `question` 三张表，其余 8 张无 `deleted` 字段，删除策略需统一。

## 进度

- [x] 第 1~7 周：数据库、骨架、鉴权、用户管理、题库、Excel 导入导出
- [x] 第 8~9 周：试卷组卷、考试发布与考生分配
- [x] 第 10~11 周：学生端登录、考试列表、在线答题（验收 U1~U14 全过）
- [x] 第 12 周：交卷自动判分、成绩与解析、教师阅卷、统计导出、发布撤销、个人信息
- [x] 第 12 周文档：设计说明、界面原型、交互规则 R41~R46、缺口 G1~G8、验收记录 U1~U14
- [ ] 第 12 周遗留缺口 G3/G4/G5/G7（试卷快照、切屏上报、首页概览、统计口径）
- [ ] 第 13~14 周：统计增强与安全加固