# 工作区定位：学校软件工程综合实践课

本工作区 project_01 是学校「软件工程综合实践」课程的专属项目工作区。
用户关于该实践课的一切问题（需求梳理、编码、调试、文档、答辩材料）都在此工作区内处理。

---

## 项目：在线考试系统（exam）

课程项目，题目为「在线考试系统」。需求来源见 docs/pdf/在线考试系统需求与操作流程文档.pdf（文本见 docs/txt/）。

### 目录结构

project_01/
├── AGENTS.md                     本文件
├── README.md                     项目说明（进度部分可能滞后，以本文件为准）
├── docs/                         课程 PDF、需求文档、每周产出文档
│   ├── 第N周-上午-软件工程综合实践教程.pdf    产出：需求/设计/文档/测试/答辩
│   ├── 第N周-下午-软件开发项目实训教程.pdf    产出：可运行代码
│   ├── specs/                     需求规格说明书 + 需求追踪矩阵（F-xx → 接口/页面/测试）
│   ├── api/                       接口契约 openapi.yaml + 错误码表 ERROR_CODES.md
│   ├── decisions/                 架构决策记录 ADR-001~004
│   ├── checklists/                通用审核清单 + J1 阶段评审记录
│   ├── 数据库设计.md              第 2 周产出（ER 图 + 11 表数据字典）
│   ├── 认证与权限设计.md          第 4 周产出
│   ├── 实验报告-用户管理模块.md    第 5 周产出
│   ├── 用户管理接口测试流程.md     第 5 周产出
│   ├── 登录接口文档.md            第 4 周产出
│   ├── prototypes/                第 3 周产出（界面原型 PNG）
│   └── 第N周-*.md                第 6~12 周的每周产出文档
├── exam-backend/                 Spring Boot 后端
│   ├── sql/schema.sql            建表脚本（手动执行，勿放 resources）
│   └── src/{main,test}/java/com/hxf/exambackend01/
├── exam_front/                   Vue 3 + Vite 前端（PC 管理端）
└── exam-student/                 Uniapp 学生端（H5 / 小程序，第 10 周起）

### 技术栈与版本

| 层 | 选型 |
|---|---|
| 后端框架 | Spring Boot 3.2.5 |
| JDK | 编译目标 17，本机运行 JDK 21+ |
| 持久层 | MyBatis-Plus 3.5.7（mybatis-plus-spring-boot3-starter） |
| 数据库 | MySQL 8.x，库 hxf_exam |
| 鉴权 | Spring Security + JWT（jjwt 0.12.x），BCrypt |
| 构建 | Maven（有 wrapper），后端端口 8080 |
| 前端 | Vue 3.5 + Vite 8 + Element Plus 2.14 + Pinia 4 + vue-router 4 + axios |
| 前端端口 | 5173，/api 由 Vite 代理转发到 8080（rewrite 去掉 /api 前缀） |

### 数据库

- 建表脚本：exam-backend/sql/schema.sql，共 11 张表，含 3 个角色与 admin 账号
- 脚本含 DROP TABLE IF EXISTS，绝不能放进 src/main/resources/，否则启动时会清空数据
- 数据库口令与 JWT 密钥不入库：application.yml 只读环境变量（DB_PASSWORD / JWT_SECRET）或本地 config/application-local.yml；样例见 config/application-local.yml.example
- admin 初始密码 123456，首次登录后由 AuthServiceImpl 自动升级为 BCrypt 密文
- question_category 表没有 (parent_id, name) 唯一索引，同级重名只在 Java 层校验，直接跑 SQL 可绕过
- question_category 物理删除；question / sys_user / paper 逻辑删除（@TableLogic）

### 当前进度（第 16 周：功能、测试与部署交付已完成）

- [x] 数据库设计与建表脚本
- [x] Spring Boot + MyBatis-Plus 骨架，冒烟测试通过
- [x] 11 张表实体映射
- [x] 统一响应体 R + 全局异常处理
- [x] 登录鉴权（JWT + BCrypt）
- [x] 用户与角色管理：7 个接口 + 用户管理页
- [x] 题库管理：9 个接口 + 分类管理页 + 题目管理页（第 6 周）
- [x] 题库 Excel 批量导入导出（第 7 周）
- [x] 试卷组卷（第 8 周）
- [x] 考试管理与发布（第 9 周）
- [x] 学生端登录与考试列表（第 10 周）
- [x] 学生在线答题（第 11 周，验收 U1~U14 全过）
- [x] 交卷判分、成绩查询、教师阅卷、统计导出、个人信息（第 12 周代码）
- [x] 开考记录与个人截止时刻（第 12 周补齐缺口 G2：`exam_student.start_time` + `POST /exam/{id}/start`）
- [x] 第 14 周：角色级接口鉴权、图形验证码、切屏上报与违规判定、教师/学生端收口、统一 401/403
- [x] 第 15 周：题型字典收口、40 个后端测试、PC 端/学生端构建、jar 打包
- [x] 第 16 周：外置配置、启动自检、部署脚本与 Nginx 配置
- [ ] 后续可改进：操作日志、试卷快照、阅卷连续批改、Nginx 实机反向代理验证

### 文档产出（每周上午篇要求）

| 周次 | 文档 | 状态 |
|---|---|---|
| 第 1 周 | docs/specs/需求规格说明书.md | 已补 |
| 第 2 周 | docs/数据库设计.md | 已补 |
| 第 3 周 | docs/prototypes/*.png | 已完成 |
| 第 4 周 | docs/认证与权限设计.md、登录接口文档.md | 已完成 |
| 第 5 周 | docs/实验报告-用户管理模块.md、用户管理接口测试流程.md | 已完成 |
| 第 6 周 | docs/第6周-题库管理-界面原型说明.md、交互规则清单R1-R10、已知缺口汇总G1-G8 | 已完成 |
| 第 7 周 | docs/第7周-题库导入导出-设计说明.md、导入导出-界面原型说明.md、交互规则清单R11-R16.md、已知缺口汇总G1-G8.md | 已完成 |
| 第 8 周 | docs/第8周-试卷管理与组卷-设计说明.md、第8周-试卷管理-界面原型说明.md、第8周-交互规则清单R17-R22.md、第8周-已知缺口汇总G1-G8.md | 已完成 |
| 第 9 周 | docs/第9周-考试管理与发布-设计说明.md、第9周-考试管理-界面原型说明.md、第9周-交互规则清单R23-R28.md、第9周-已知缺口汇总G1-G8.md | 已完成 |
| 第 10 周 | docs/第10周-学生端基础-设计说明.md、第10周-学生端基础-界面原型说明.md、第10周-交互规则清单R29-R34.md、第10周-已知缺口汇总G1-G8.md | 已完成 |
| 第 11 周 | docs/第11周-学生在线答题-设计说明.md、第11周-学生在线答题-界面原型说明.md、第11周-交互规则清单R35-R40.md、第11周-已知缺口汇总G1-G8.md、第11周-验收记录-U1-U14.md | 已完成 |
| 第 12 周 | docs/第12周-交卷判分与成绩管理-设计说明.md、第12周-成绩管理与统计-界面原型说明.md、第12周-交互规则清单R41-R46.md、第12周-已知缺口汇总G1-G8.md、第12周-验收记录-U1-U14.md | 已完成 |
| 第 13 周 | docs/第13周-成绩管理与统计-设计说明.md 等 5 份文档 | 已完成 |

### 课程进度（16 周，两门课合并）

- 上午 4 课时《软件工程综合实践》：工程过程，产出文档/图/原型
- 下午 4 课时《软件开发项目实训》：编码实战，产出可运行代码
- 路线：1~2 需求 → 3~9 设计+开发 → 10~12 学生端+判分 → 13~14 统计+安全 → 15 测试 → 16 部署+答辩
- 当前：第 16 周交付完成（安全加固、测试、打包、部署配置），实验报告已生成到 `docs/实验报告-20232123148-贺雪峰/`

### 后端接口清单

| 模块 | 接口 |
|---|---|
| 认证 | GET /auth/captcha、POST /auth/login |
| 用户 | GET /user/page、GET /user/roles、POST /user、PUT /user、DELETE /user/{id}、PUT /user/{id}/status/{status}、PUT /user/{id}/reset-password |
| 分类 | GET /category/tree、POST /category、PUT /category、DELETE /category/{id} |
| 题目 | GET /question/page、GET /question/{id}、POST /question、PUT /question、DELETE /question/{id} |
| 导入导出 | POST /question/import、GET /question/export、GET /question/template（后两个返回文件流，不包 R） |
| 试卷 | GET /paper/page、GET /paper/{id}、POST /paper、PUT /paper、DELETE /paper/{id}、POST /paper/random |
| 考试 | GET /exam/page、GET /exam/students、GET /exam/{id}、POST /exam、PUT /exam、DELETE /exam/{id}、PUT /exam/{id}/publish、PUT /exam/{id}/unpublish、GET /exam/{id}/students、PUT /exam/{id}/students、DELETE /exam/{examId}/students/{studentId} |
| 学生答题 | GET /exam/my、POST /exam/{id}/start、POST /exam/{id}/submit、GET /exam/{id}/result、GET /exam/{id}/my-detail |
| 判分与成绩 | GET /exam/{id}/results、GET /exam/{id}/results/{studentId}、PUT /exam/{id}/results/{studentId}/grade、GET /exam/{id}/statistics、GET /exam/{id}/results/export（文件流，不包 R） |
| 个人信息 | GET /profile、PUT /profile、PUT /profile/password |

SecurityConfig 开启 `@EnableMethodSecurity`，放行 `/auth/login`、`/auth/captcha`、`/hello`，其余接口需要登录。控制器通过 `@PreAuthorize` 做角色限制：用户管理仅 ADMIN；题库、试卷、考试与成绩教师侧为 ADMIN / TEACHER；学生侧接口为 STUDENT；删除操作仅 ADMIN。未登录返回 HTTP 401，角色不足返回 HTTP 200 + 业务码 403。

### 题库模块的关键约定（第 6 周）

| 项 | 约定 |
|---|---|
| 题型 | type 整数：1 单选 2 多选 3 判断 4 填空 5 简答；前端用字符串 SINGLE/MULTI/JUDGE/FILL/SHORT |
| 选项 | 只有选择题有值，存 JSON 数组字符串（TEXT 而非 MySQL JSON 类型），其余为 NULL |
| 答案 | 单选 "B"；多选 "A,C"（逗号分隔、保存前排序）；判断 "A" 对 / "B" 错；填空 "北京,上海"；简答整段文本 |
| 分类层级 | parent_id = 0 表示顶级，绝不能用 NULL；树由后端 buildTree 递归组装 |
| 字段名差异 | 前端 stem ↔ 数据库 content；查询参数 keyword 用于 LIKE content |
| 创建人 | creatorId 由后端从 SecurityContext 取 username 再查库，不能前端传 |
| 性能 | page() 里批量查分类名与用户名做成 Map，toVO 不再查库（避免第 5 周的 N+1） |
| 现状数据 | 分类三级：计算机网络/数据结构 共 2 个一级、11 个二级、22 个三级；题目 29+ 道（23 条导入 + 测试用例） |

### 前端现状

| 文件 | 作用 |
|---|---|
| views/LoginPage.vue | 登录页 |
| views/Layout.vue | 后台壳：侧边栏（6 个菜单）+ 顶栏 + router-view |
| views/user/UserList.vue | 用户管理：搜索 + 表格 + 分页 + 对话框 |
| views/question/CategoryList.vue | 分类管理：el-tree + 三级增删改 |
| views/question/QuestionList.vue | 题目管理：4 筛选 + 5 种题型联动表单 + 预览 |
| views/paper/PaperList.vue | 试卷管理：手动/随机组卷 + 题目预览 + 编辑 |
| views/exam/ExamList.vue | 考试管理：发布/撤销 + 考生分配 |
| views/result/ResultList.vue | 成绩管理：统计 + 阅卷 + 导出 |
| views/profile/Profile.vue | 个人信息与修改密码 |
| utils/request.js | axios 封装：baseURL /api、自动带 token、统一解包与错误提示 |
| api/{auth,user,question,paper,exam,result,profile}.js | 接口函数层 |

### 课程材料与仓库的已知差异

1. 课程用数据库名 exam，本仓库用 hxf_exam
2. 课程包名 com.exam，本仓库 com.hxf.exambackend01
3. 教程布局文件名 Home.vue，本仓库为 Layout.vue
4. 学生端是 Uniapp 移动端（第 10 周起，独立 exam-student 工程），exam_front 是 PC 管理端
5. 教程路径写 db/schema.sql，实际为 exam-backend/sql/schema.sql

### 第 7 周要点（导入导出）

| 项 | 约定 |
|---|---|
| 依赖 | EasyExcel 3.3.4；application.yml 上传上限 10MB |
| 模板 | 11 列：题型/题干/分类/选项A~D/正确答案/难度/分值/解析；按表头名匹配，顺序可换、名字不可改 |
| 必需列 | 只校验「题型、题干、分类、正确答案」四列，其余为选填 |
| 逐行校验 | 合法行入库，非法行返回 `{row, reason}`，`row` 是 Excel 行号（含表头，从 1 起） |
| onException | 单元格类型转换失败必须 `return`（继续读），其它异常 `throw`；漏了 return 会整份文件 500 |
| 表头校验 | 在 invokeHeadMap 里抛 BusinessException；若被包成 ExcelAnalysisException 需先剥 cause |
| 导出 | 复用 buildWrapper，不分页，列与模板一致，可闭环再导入 |
| 文件流接口 | 不包 R，返回 void + HttpServletResponse，中文名用 filename*=utf-8'' |
| 前端下载 | 原生 axios + responseType:'blob' + 手动补 /api + 手动带 token，绕开 request.js |

### 已知缺口

第 14~16 周已补齐角色级授权、验证码、切屏上报、错题解析、测试与部署配置。各周缺口记录见 `docs/第N周-已知缺口汇总G1-G8.md`；仍可改进的项目包括操作日志、试卷快照、阅卷“保存并批下一份”和 Nginx 实机反向代理验证。答辩与代码走查按此说明核对。

### Git

- 远端：git@github.com:xiaoxue-ixue/hxf-exam-system.git（SSH，不需要走代理端口）
- 主分支：main
- 提交信息用 Conventional Commits + 中文：`feat(weekN): 说明` / `fix:` / `docs:` / `chore:`
- docs/pdf/*.pdf 与 docs/txt/*.txt 属付费课程材料及其提取文本，已在 .gitignore 排除

### 本机注意事项

- 开发 IDE 是 **IntelliJ IDEA**（不是 VS Code；工具环境里报的 "IDE: VS Code" 是错的，别按 VS Code 说）。
  代码在哪、Git 面板叫什么，都按 IDEA 来讲：Git 提交/推送在 IDEA 的 Commit 工具窗口（Ctrl+K / Ctrl+Shift+K），
  IDEA 按 UTF-8 处理提交信息，中文不会乱码；终端用 IDEA 自带 Terminal（PowerShell）。
- Windows PowerShell 5.1（不是 pwsh 7）；含中文的 .ps1 必须存为 UTF-8 with BOM
- .ps1 中不要用行首 --flag（会被当成递减运算符），改用数组 splatting
- Get-Content 读 UTF-8 中文可能乱码，判断编码用 [System.IO.File]::ReadAllBytes
- 本机无 ~/.m2/settings.xml；Maven 首次构建需要联网
- Vite 8 在受限终端里可能因 spawn EPERM 起不来，用 IDEA 自带终端或完整权限终端启动
- 工具终端的路径白名单可能仍指向改名前的旧路径（D:\Java实战项目\hxf\project_01），
  对当前路径 D:\Java Hands-on Project\hxf\project_01 执行 Write/Edit/Delete 会被拒绝；
  遇到这种情况改为输出代码或写临时目录，由用户手动复制
