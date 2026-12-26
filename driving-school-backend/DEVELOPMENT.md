# 驾校管理系统后端 — 开发文档

本文档面向参与 **driving-school-backend** 开发与部署的工程师，基于当前仓库代码整理。接口明细以 Swagger 为准。

---

## 项目简介

**驾校管理系统后端**（`com.drivingschool:driving-school-backend`）为单体 Spring Boot 应用，提供驾校业务 REST API，覆盖：

- 系统用户与认证（JWT）
- 学员、教练、车辆管理
- 课程配置与培训预约
- 考试安排与报名
- 收费与财务统计
- 电子合同、学时签到、报名审核、招生渠道
- 通知公告、预约提醒、在线刷题、满意度调查
- AI 助手对话（流式 / 同步）、教学视频、学员档案附件
- 教练绩效核算与排名、教练排班
- 运营数据统计与操作日志

本仓库同时包含 PC 管理后台（`driving-school-frontend`，Vue 3 + Element Plus）与小程序端（`driving-school-miniapp`，uni-app）；本服务默认监听 `8080`，统一前缀为 `/api`。

---

## 技术栈

| 类别 | 技术 | 版本（pom 中声明） |
|------|------|-------------------|
| 语言 / 运行时 | Java | 21 |
| 框架 | Spring Boot | 3.2.5 |
| Web | spring-boot-starter-web | 随 Boot |
| 安全 | Spring Security + JWT (jjwt) | jjwt 0.12.5 |
| ORM | MyBatis-Plus | 3.5.6 |
| 数据库 | MySQL | mysql-connector-j（runtime） |
| 缓存 | Spring Data Redis | 随 Boot |
| 校验 | spring-boot-starter-validation | 随 Boot |
| AOP | spring-boot-starter-aop | 随 Boot |
| API 文档 | SpringDoc OpenAPI | 2.5.0 |
| 工具库 | Hutool、Lombok | 5.8.27 / 随 Boot |

---

## 项目结构

本仓库为 **单模块 Maven 项目**（非多模块），根目录仅一个 `pom.xml`。

```
driving-school-backend/
├── pom.xml                          # Maven 构建与依赖
├── DEVELOPMENT.md                   # 本文档
├── src/main/java/com/drivingschool/
│   ├── DrivingSchoolApplication.java # 启动类，@MapperScan("com.drivingschool.*.mapper")
│   ├── common/                      # 公共层
│   │   ├── config/                  # Security、JWT 过滤器、CORS、MyBatis-Plus、Jackson、AOP 日志、异步/缓存/限流/定时任务、WebMvc 等
│   │   ├── constant/                # 业务常量（学时、及格分等）
│   │   ├── enums/                   # 角色、状态等枚举
│   │   ├── exception/               # BusinessException、全局异常处理
│   │   ├── result/                  # 统一响应 R、分页 PageResult
│   │   └── utils/                   # JwtUtils、RedisUtils
│   ├── system/                      # 认证、用户、操作日志
│   ├── student/                     # 学员（含教练行级过滤、档案附件）
│   ├── coach/                       # 教练、绩效、排班、教练-学员分配
│   ├── vehicle/                     # 车辆
│   ├── course/                      # 课程配置、培训预约（Lesson）
│   ├── checkin/                     # 学时签到
│   ├── exam/                        # 考试与报名（含教练代报名）
│   ├── finance/                     # 收费、分期
│   ├── contract/                    # 电子合同
│   ├── registration/                # 报名审核
│   ├── channel/                     # 招生渠道
│   ├── notification/                # 通知公告
│   ├── reminder/                    # 预约提醒
│   ├── practice/                    # 在线刷题
│   ├── survey/                      # 满意度调查
│   ├── ai/                          # AI 助手（流式/同步对话、会话历史）
│   ├── video/                       # 教学视频
│   └── statistics/                  # 数据统计
├── src/main/resources/
│   ├── application.yml              # 公共配置
│   ├── application-dev.yml          # 开发环境
│   ├── application-prod.yml         # 生产环境（支持环境变量）
│   ├── schema.sql                   # 库表 DDL + 初始数据
│   ├── migration/                   # 存量库增量迁移 SQL（并发唯一约束等）
│   └── mapper/                      # 预留 MyBatis XML 目录（当前无自定义 XML）
└── src/test/java/                   # 测试代码（并发核心链路单元测试：ExamServiceTest / LessonServiceTest）
```

### 业务包分层约定

每个业务域通常包含：

| 包 | 职责 |
|----|------|
| `controller` | REST 接口，`@Tag` + `@Operation` 供 Swagger |
| `service` | 业务逻辑 |
| `mapper` | MyBatis-Plus `BaseMapper` |
| `entity` | 表实体，`@TableName` / `@TableLogic` |
| `dto` | 查询、创建等入参（部分模块有） |

---

## 环境要求

| 组件 | 要求 |
|------|------|
| JDK | **21**（与 `pom.xml` 中 `java.version` 一致） |
| Maven | 3.8+（推荐 3.9+） |
| MySQL | 5.7+ / 8.x，字符集 `utf8mb4` |
| Redis | 用于 Token 黑名单等；开发环境可本地启动 |
| IDE | IntelliJ IDEA / Eclipse 等（仓库含 `.idea`，可按团队规范忽略） |

---

## 快速开始

### 1. 克隆与进入目录

```bash
git clone <你的仓库地址>
cd driving-school-backend
```

### 2. 初始化数据库

在 MySQL 中执行初始化脚本（会创建库 `driving_school` 并插入演示用户与课程）：

```bash
mysql -u root -p < src/main/resources/schema.sql
```

或在客户端中打开并执行 `src/main/resources/schema.sql`。

### 3. 配置开发环境

编辑 `src/main/resources/application-dev.yml`，按本地环境修改数据源与 Redis（**勿将真实密码提交到版本库**）：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/driving_school?...
    username: root
    password: <你的密码>
  data:
    redis:
      host: localhost
      port: 6379
      password:        # 无密码可留空
      database: 0

jwt:
  secret: <足够长的 HS256 密钥>
```

默认激活 profile 为 `dev`（见 `application.yml` 中 `spring.profiles.active`）。

### 4. 编译与运行

```bash
# 编译
mvn clean package -DskipTests

# 运行（开发）
mvn spring-boot:run

# 或运行打好的 jar
java -jar target/driving-school-backend-1.0.0.jar
```

### 5. 验证

| 项 | 地址 |
|----|------|
| 服务根路径 | `http://localhost:8080/api` |
| Swagger UI | `http://localhost:8080/api/swagger-ui.html` |
| OpenAPI JSON | `http://localhost:8080/api/v3/api-docs` |

登录示例（需 `Content-Type: application/json`）：

```http
POST /api/auth/login
{
  "username": "your_username",
  "password": "your_password"
}
```

响应 `data` 中含 `accessToken`、`refreshToken`、`expiresIn`（秒）。

---

## 配置说明

### 公共配置（`application.yml`）

| 配置项 | 说明 |
|--------|------|
| `server.port` | 默认 `8080` |
| `server.servlet.context-path` | 统一前缀 `/api` |
| `spring.profiles.active` | 默认 `dev` |
| `spring.jackson.date-format` | `yyyy-MM-dd HH:mm:ss`，时区 `Asia/Shanghai` |
| `mybatis-plus.global-config.db-config` | 雪花 ID、`deleted` 逻辑删除 |
| `springdoc.*` | Swagger UI 与 api-docs 路径 |
| `avatar.upload-dir` | 头像本地目录，默认 `./avatars` |
| `avatar.base-url` | 头像访问前缀，默认 `/api/avatars` |

### 开发环境（`application-dev.yml`）

- MySQL、Redis、JWT 密钥与过期时间写在本文件。
- MyBatis SQL 日志：`StdOutImpl`（控制台打印 SQL）。

### 生产环境（`application-prod.yml`）

支持环境变量覆盖，示例：

| 环境变量 | 含义 | 默认值 |
|----------|------|--------|
| `DB_HOST` | 数据库主机 | `localhost` |
| `DB_PORT` | 端口 | `3306` |
| `DB_NAME` | 库名 | `driving_school` |
| `DB_USER` | 用户名 | `root` |
| `DB_PASS` | 密码 | `root` |
| `REDIS_HOST` | Redis 主机 | `localhost` |
| `REDIS_PORT` | Redis 端口 | `6379` |
| `REDIS_PASS` | Redis 密码 | 空 |
| `JWT_SECRET` | JWT 签名密钥 | 内置占位（**生产必须更换**） |

JWT 过期时间（毫秒，两环境一致）：

| 配置项 | 值 | 含义 |
|--------|-----|------|
| `jwt.access-token-expiration` | `7200000` | Access Token 约 2 小时 |
| `jwt.refresh-token-expiration` | `604800000` | Refresh Token 约 7 天 |

启动生产配置：

```bash
java -jar driving-school-backend-1.0.0.jar --spring.profiles.active=prod
```

---

## 数据库

### 库名

`driving_school`（`utf8mb4`）

### 表一览

| 表名 | 说明 |
|------|------|
| `sys_user` | 系统用户（角色、状态、逻辑删除） |
| `sys_log` | 操作日志（AOP 写入，无逻辑删除） |
| `student` | 学员档案 |
| `coach` | 教练 |
| `vehicle` | 车辆 |
| `course` | 科目/课程配置（学时、单价） |
| `lesson` | 培训预约 |
| `check_in` | 学时签到记录 |
| `exam` | 考试场次 |
| `exam_enrollment` | 考试报名与成绩 |
| `payment` | 收费记录 |
| `installment_plan` / `installment_detail` | 分期付款计划与明细 |
| `contract` | 电子合同（编号、金额、签署状态） |
| `coach_student` | 教练-学员分配关系 |
| `coach_evaluation` | 教练评价 |
| `coach_schedule` | 教练排班 |
| `coach_performance` | 教练绩效考核 |
| `registration` | 报名审核 |
| `channel` / `student_channel` | 招生渠道与学员渠道来源 |
| `notification` | 通知公告 |
| `reminder` | 预约提醒 |
| `time_slot_template` | 课时段模板 |
| `vehicle_maintenance` | 车辆维保记录 |
| `student_progress` | 学员科目进度 |
| `satisfaction_survey` | 满意度调查 |
| `question_bank` | 题库（科目一/四） |
| `practice_record` / `practice_favorite` | 刷题记录与收藏 |
| `student_attachment` | 学员附件 |
| `video` | 教学视频 |
| `chat_history` | AI 助手聊天记录（按用户/会话隔离） |

### 初始化脚本

路径：`src/main/resources/schema.sql`

- 建库、建表、索引
- 插入 4 个演示账号（见 [附录：默认账号](#附录)）
- 插入 C1/C2 科目课程配置

### 迁移说明

项目 **未使用** Flyway/Liquibase；结构变更需手动维护 `schema.sql` 或在数据库执行 DDL。业务表普遍含 `deleted` 字段，由 MyBatis-Plus 全局逻辑删除处理。

---

## 分层架构说明

```
HTTP 请求
    ↓
CorsFilter → JwtAuthenticationFilter → Spring Security 授权
    ↓
Controller（@PreAuthorize 方法级权限）
    ↓
Service（业务规则、事务）
    ↓
Mapper（MyBatis-Plus BaseMapper / 条件构造）
    ↓
MySQL
```

**横切能力：**

- **统一响应**：`R<T>`，`code=200` 表示成功；业务失败常用 `BusinessException` 或 `R.fail(code, message)`。
- **分页**：MyBatis-Plus `Page` + 封装 `PageResult`（`records/total/pageNum/pageSize/pages`）。
- **主键**：`IdType.ASSIGN_ID`（雪花）。
- **时间字段**：`createTime` / `updateTime` 由 `MetaObjectHandler` 自动填充。
- **Long 序列化**：Jackson 将 `Long` 转为字符串，避免前端精度丢失。
- **时间格式**：`LocalDateTime` 由 `JacksonConfig` 全局统一为 `yyyy-MM-dd HH:mm:ss`，反序列化同时兼容空格分隔与 ISO 格式（`yyyy-MM-dd'T'HH:mm:ss`），解决前端日期组件与后端解析不匹配问题。
- **操作日志**：带 `@Operation` 的接口由 `LogAspect` 记录到 `sys_log`（异步线程池 `async-log-`）。

---

## API 说明

> 以下路径均相对于 **context-path**：实际 URL = `http://host:port/api` + 路径。  
> 除白名单外，请求头需携带：`Authorization: Bearer <accessToken>`。

### 白名单（无需登录）

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/auth/login` | 登录 |
| POST | `/auth/refresh` | 刷新 Token |
| GET | `/swagger-ui/**`、`/v3/api-docs/**`、`/swagger-ui.html` | API 文档 |
| GET | `/avatars/**` | 头像静态资源 |

### 认证与用户（`system`）

| 前缀 | 主要接口 | 权限要点 |
|------|----------|----------|
| `/auth` | `login`、`refresh`、`logout`、`info`、`change-password`、`avatar` | 登录/刷新公开；其余需认证 |
| `/users` | 用户 CRUD、重置密码、启用/禁用 | `@PreAuthorize("hasRole('ADMIN')")` |
| `/logs` | 操作日志分页查询 | 仅 `ADMIN` |

### 学员（`/students`）

| 接口 | 说明 | 角色 |
|------|------|------|
| `GET` | 学员分页列表 | `ADMIN` / `STAFF` / `COACH`（教练经行级过滤仅返回名下学员） |
| `POST` | 报名登记 | `ADMIN` / `STAFF` |
| `PUT /{id}`、`PUT /{id}/status` | 修改、状态变更 | `ADMIN` / `STAFF` |
| `GET /{id}`、`/{id}/coach`、`/{id}/progress`、`/{id}/timeline` | 详情、教练、进度、时间线 | `ADMIN` / `STAFF` / `COACH`（教练须为名下学员） |
| `GET /me` | 当前学员信息 | `STUDENT` |
| `PUT /me`、`GET /me/coaches`、`GET /me/progress` | 学员自助信息、教练、进度 | `STUDENT` |
| `POST /{id}/attachments/upload`、`GET /{id}/attachments`、`DELETE /{id}/attachments/{attachmentId}` | 学员档案附件（身份证/体检/照片/合同）上传、查询、删除 | 上传/删除：`ADMIN` / `STAFF`；查询：`ADMIN` / `STAFF` / `COACH`（当前仅角色校验，无行级过滤，见 IDOR 已知缺口） |

### 教练（`/coaches`）

| 接口 | 说明 | 角色 |
|------|------|------|
| `GET /me`、`GET /me/students` | 当前教练信息、名下学员 | `COACH` |
| `GET` | 教练列表 | `ADMIN` / `STAFF` / `STUDENT` |
| `GET /{id}`、`/{id}/schedule`、`/{id}/students`、`/{id}/assignments` | 详情、课表、学员、分配记录 | `ADMIN` / `STAFF` |
| `POST`、`PUT /{id}`、`PUT /{id}/status` | 新增、修改、状态变更 | `ADMIN` |
| `POST /{coachId}/assign`、`PUT /assignments/{id}/reassign`、`PUT /assignments/{id}/release` | 学员分配/改派/释放 | `ADMIN` / `STAFF` |
| `POST /{coachId}/evaluations` | 学员提交教练评价 | `STUDENT` |
| `GET /{id}/evaluations` | 教练评价列表 | `ADMIN` / `STAFF` |

### 教练绩效（`/coaches/performance`）

| 接口 | 说明 | 角色 |
|------|------|------|
| `POST /calculate?month=YYYY-MM` | 计算月度绩效（汇总课时/考试/评价） | `ADMIN` / `STAFF` |
| `GET /coach/{id}` | 查询教练绩效记录（教练仅限本人） | `ADMIN` / `STAFF` / `COACH` |
| `GET /ranking?month=YYYY-MM` | 月度绩效排名 | `ADMIN` / `STAFF` / `COACH` |

### 教练排班（`/coach-schedules`）

| 接口 | 说明 | 角色 |
|------|------|------|
| `POST`、`POST /batch` | 新增 / 批量新增排班 | `COACH` |
| `GET /my` | 我的排班列表 | `COACH` |
| `GET /coach/{coachId}` | 指定教练排班 | 全体已认证 |
| `DELETE /{id}` | 删除排班 | `COACH` |

> 排班为教练自助维护，用于课时预约的空闲时段匹配（配合 `/lessons/available-time-slots`）。

### 车辆（`/vehicles`）

| 接口 | 说明 | 角色 |
|------|------|------|
| `GET`、`GET /{id}`、`GET /available` | 列表、详情、可用车辆 | `ADMIN` / `STAFF` |
| `POST`、`PUT /{id}`、`PUT /{id}/status` | 新增、修改、状态变更 | `ADMIN` |
| `POST /{vehicleId}/maintenance` | 添加维保记录 | `ADMIN` |
| `GET /{vehicleId}/maintenance`、`GET /maintenance/expiring` | 维保记录、临期提醒 | `ADMIN` / `STAFF` |

### 课程（`/courses`）

科目配置列表与详情（只读接口，无方法级 `@PreAuthorize`）。

### 培训预约（`/lessons`）

| 接口 | 说明 | 角色 |
|------|------|------|
| `GET` | 分页列表 | 已认证 |
| `POST` | 创建预约 | `STUDENT` / `STAFF` / `ADMIN` |
| `PUT /{id}/confirm`、`complete`、`confirm-complete` | 确认/完成课时 | `COACH` / `STAFF` / `ADMIN` |
| `PUT /{id}/cancel` | 取消 | 多角色 |
| `GET /calendar`、`GET /available-slots` | 日历、空闲时段 | 已认证 |

### 考试（`/exams`）

| 接口 | 说明 | 角色 |
|------|------|------|
| `GET` | 考试安排列表 | 已认证 |
| `POST` | 创建场次 | `STAFF` / `ADMIN` |
| `POST /{examId}/enroll` | 报名（学员自助报名；教练可为**名下学员**代报名） | `STUDENT` / `COACH` / `STAFF` / `ADMIN` |
| `PUT /enrollments/{id}/result` | 录入成绩 | `STAFF` / `ADMIN` |
| `GET /enrollments`、`GET /students/{id}/exam-history` | 报名列表、学员历史 | `STAFF` / `ADMIN` / `STUDENT` / `COACH` |

考试类型字段示例：`SUBJECT_1` ~ `SUBJECT_4`（见实体与业务代码）。

### 财务（`/finance`）

| 接口 | 说明 | 角色 |
|------|------|------|
| `GET /payments` | 收费分页（多条件筛选） | `ADMIN` / `STAFF` |
| `POST /payments` | 新增收费（操作人取自当前用户） | `ADMIN` / `STAFF` |
| `GET /payments/my` | 学员本人缴费记录 | `STUDENT` |
| `GET /payments/student/{id}` | 指定学员缴费记录 | `ADMIN` / `STAFF` |
| `GET /summary` | 收费汇总 | `ADMIN` / `STAFF` |
| `GET /daily` | 日报 | `ADMIN` / `STAFF` |
| `POST /payments/{id}/refund` | 退费处理 | `ADMIN` |
| `GET /coach-settlement` | 教练结算 | `ADMIN` |

> 学员查询缴费走 `/payments/my` 自动绑定当前登录学员ID；详情类接口仅对 `ADMIN` / `STAFF` 开放，教练/学员均无法越权查看他人缴费记录。

### 分期付款（`/finance/installments`）

| 接口 | 说明 | 角色 |
|------|------|------|
| `GET /stats` | 分期统计 | `STAFF` / `ADMIN` |
| `GET /plan`、`POST /plan` | 分期计划查询 / 创建 | `STAFF` / `ADMIN` |
| `GET /plan/student/{id}` | 指定学员分期计划 | `STAFF` / `ADMIN` / `STUDENT`（仅本人） |
| `GET /detail/{planId}` | 分期明细 | `STAFF` / `ADMIN` / `STUDENT`（仅限查看本人计划，见下方 IDOR 说明） |
| `POST /detail/{id}/pay` | 单期缴费 | `STAFF` / `ADMIN` |

### 数据统计（`/statistics`）

| 接口 | 说明 | 角色 |
|------|------|------|
| `GET /overview` | 概览 | `ADMIN` / `STAFF` |
| `GET /revenue?period=month` | 收入趋势 | `ADMIN` / `STAFF` |
| `GET /enrollment` | 报名趋势 | `ADMIN` / `STAFF` |
| `GET /pass-rate?groupBy=subject` | 通过率 | `ADMIN` / `STAFF` / `COACH` |
| `GET /coach-ranking` | 教练排行 | `ADMIN` / `STAFF` |
| `GET /vehicle-usage` | 车辆使用率 | `ADMIN` / `STAFF` |
| `GET /dashboard` | 角色仪表盘 | 已认证（按角色返回差异化数据） |
| `GET /export/students`、`GET /export/finance` | 学员/财务导出 | `ADMIN` |

完整参数与响应模型请访问 **Swagger UI**。

### 学时签到（`/check-in`）

| 接口 | 说明 | 角色 |
|------|------|------|
| `POST /{lessonId}/check-in` | 学员签到（现场打卡） | `STUDENT` / `COACH` / `STAFF` / `ADMIN` |
| `PUT /{lessonId}/check-out` | 学员签退 | `STUDENT` / `COACH` / `STAFF` / `ADMIN` |
| `GET /{lessonId}` | 课时签到记录 | `COACH` / `STAFF` / `ADMIN` |

> **注意**：`STUDENT` 签到自动绑定当前登录学员ID，不能代其他学员操作；`COACH` 只能操作自己负责课时的签到（`checkCoachLessonAccess` 归属校验，见 `CheckInController`）。

### 电子合同（`/contracts`）

| 接口 | 说明 | 角色 |
|------|------|------|
| `POST` | 创建合同（自动生成合同编号） | `STAFF` / `ADMIN` |
| `GET /{id}` | 合同详情 | `STAFF` / `ADMIN` / `STUDENT` / `COACH` |
| `GET /{id}/download` | 下载合同（生成排版好的 HTML 文件存档） | `STAFF` / `ADMIN` / `STUDENT` / `COACH` |
| `GET /student/{studentId}` | 学员合同列表 | `STAFF` / `ADMIN` / `STUDENT` / `COACH` |
| `GET` | 合同分页查询 | `STAFF` / `ADMIN` / `STUDENT` / `COACH` |
| `PUT /{id}/sign` | 签署合同 | `STUDENT` / `STAFF` / `ADMIN` |

> **注意**：合同查询/下载接口对 `STUDENT` 做了 IDOR 防护——强制使用当前登录用户关联的学员ID（`resolveStudentId`），且详情/签署/下载均校验合同归属（`checkStudentContractAccess`），学员只能查看、下载和签署自己的合同；对 `COACH` 做了行级过滤——只能查看/下载**自己名下学员**的合同，分页查询与学员列表均按 `getCoachOwnedStudentIds`（复用 `CoachStudentService.getStudentIdsByCoachId`）过滤，详情/下载额外校验 `checkCoachContractAccess`；教练无签署权限（见 `ContractController`）。

### 报名审核（`/registrations`）

报名审核与受理接口仅 `ADMIN` / `STAFF` 可操作；审核状态列表可查看。

### 招生渠道（`/channels`）

招生渠道管理与统计分析接口仅 `ADMIN` / `STAFF` 可操作。

### 通知公告（`/notifications`）与预约提醒（`/reminders`）

- 查看渠道：全体已认证用户（含归属校验，只能查看发给自己的内容）
- 发布 / 创建：仅 `ADMIN` / `STAFF`

### 在线刷题（`/practice`）

刷题、错题本、收藏与答题记录接口仅 `STUDENT` 可访问，对应驾校科目一 / 科目四理论练习场景。

### 满意度调查（`/surveys`）

| 接口 | 说明 | 角色 |
|------|------|------|
| `POST` | 提交满意度评价 | `STUDENT` |
| `GET /coach/{coachId}` | 教练评价列表 | `ADMIN` / `STAFF` / `COACH` / `STUDENT` |
| `GET /coach/{coachId}/avg` | 教练平均评分 | `ADMIN` / `STAFF` / `COACH` / `STUDENT` |

> **注意**：提交时强制绑定当前登录学员ID（survey.setStudentId(student.getId())），防止伪造评价人。

### 教学视频（`/videos`）

| 接口 | 说明 | 角色 |
|------|------|------|
| `GET`、`GET /{id}`、`GET /categories` | 视频分页列表、详情、分类 | 全体已认证 |
| `POST` | 新增视频 | `ADMIN` |
| `DELETE /{id}` | 删除视频 | `ADMIN` |

### AI 助手（`/ai`）

| 接口 | 说明 | 角色 |
|------|------|------|
| `POST /chat` | 流式对话（SSE，逐字返回） | 全体已认证 |
| `POST /chat-sync` | 同步对话（一次性返回，供小程序） | 全体已认证 |
| `GET /models` | 可用模型列表 | 全体已认证 |
| `GET /conversations`、`GET /conversations/{id}`、`DELETE /conversations/{id}` | 会话历史查询 / 删除 | 全体已认证 |

> AI 会话按登录用户隔离（`userId` 归属校验），多轮对话通过 `conversationId` 关联历史消息；模型额度不足时自动切换备用模型。

### 统一响应格式

```json
{
  "code": 200,
  "message": "success",
  "data": { }
}
```

常见 `code`：`200` 成功，`400` 参数校验/格式错误，`401` 未认证/凭证错误，`403` 无权限，`404` 接口或资源不存在，`405` 请求方法不支持，`500` 业务或系统错误。

> **404 说明**：Spring Boot 3.x 中未匹配到任何 Controller/静态资源时抛出 `NoResourceFoundException`（非旧版 `NoHandlerFoundException`），`GlobalExceptionHandler` 已统一处理返回 `404`。

---

## 认证与权限

### 认证流程

1. `POST /auth/login`：Spring Security `AuthenticationManager` 校验用户名密码（BCrypt）。
2. 签发 **Access Token**（含 `userId`、`username`、`role`、`type=access`）与 **Refresh Token**（`type=refresh`）。
3. 请求携带 `Authorization: Bearer <accessToken>`，`JwtAuthenticationFilter` 解析并设置 `SecurityContext`。
4. `POST /auth/logout`：将 access token 写入 Redis 黑名单（key：`token:blacklist:<token>`，TTL 与 access 过期一致）。
5. `POST /auth/refresh`：校验 refresh token 后重新签发一对 token。

### 角色

定义于 `UserRole` 枚举，库表 `sys_user.role` 与 JWT 中 `role` 一致：

| 角色代码 | 说明 |
|----------|------|
| `ADMIN` | 管理员 |
| `STAFF` | 前台 |
| `COACH` | 教练 |
| `STUDENT` | 学员 |

Spring Security 使用 `ROLE_` 前缀，例如 `@PreAuthorize("hasRole('ADMIN')")` 对应库中 `ADMIN`。

#### 角色功能边界矩阵（参照现实驾校业务设计）

| 功能域 | ADMIN | STAFF | COACH | STUDENT |
|--------|:-----:|:-----:|:-----:|:-------:|
| 系统管理（用户/日志） | ✅ | - | - | - |
| 学员管理（增删改/审核/状态） | ✅ | ✅ | - | - |
| 学员查看（列表/详情/进度） | ✅ | ✅ | ✅（仅名下学员） | ✅（仅本人） |
| 教练管理 / 排班 / 学员分配 | ✅ | ✅ | - | - |
| 教练绩效（查看/计算/排名） | ✅ | ✅ | ✅（仅查看本人） | - |
| 车辆管理 | ✅ | ✅ | - | - |
| 课程配置 | ✅ | ✅ | - | - |
| 课时预约（创建/确认/完成/取消） | ✅ | ✅ | ✅（自己课时的确认/完成） | ✅（本人预约） |
| 学时签到 / 签退 | ✅ | ✅ | ✅（仅自己课时的学员） | ✅（本人自助） |
| 考试安排 / 成绩录入 | ✅ | ✅ | - | -（仅本人查询） |
| 考试报名 | ✅（代报名） | ✅（代报名） | ✅（仅名下学员代报名） | ✅（自助报名） |
| 电子合同（创建/作废） | ✅ | ✅ | - | -（仅查看/签署本人合同） |
| 电子合同（查看/下载） | ✅ | ✅ | ✅（仅名下学员） | ✅（仅本人合同） |
| 电子合同（签署） | ✅ | ✅ | - | ✅（仅本人合同） |
| 收费 / 分期 / 财务统计 | ✅ | ✅ | - | ✅（本人缴费记录） |
| 报名审核 / 招生渠道 | ✅ | ✅ | - | - |
| 在线刷题 / 答题记录 | - | - | - | ✅ |
| 教学视频（查看） | ✅ | ✅ | ✅ | ✅ |
| 教学视频（管理） | ✅ | - | - | - |
| AI 助手（对话 / 会话记录） | ✅ | ✅ | ✅ | ✅ |
| 满意度调查（提交） | - | - | - | ✅（报名本人教练评价） |
| 满意度调查（查询/统计） | ✅ | ✅ | ✅ | ✅ |
| 通知公告 / 预约提醒（发布） | ✅ | ✅ | - | - |
| 通知公告 / 预约提醒（查看） | ✅ | ✅ | ✅ | ✅（仅本人） |

#### 行级数据过滤（IDOR 防护）

- **学员视角**：/students/me/**、合同、缴费、满意度等接口强制取当前登录用户关联的学员记录，忽略请求参数中的学员ID；
- **教练视角**：/students 列表与统计按 `resolveStudentIdsByRole` 过滤为名下学员；详情类接口经 `checkCoachStudentAccess` 校验；课时签到经 `checkCoachLessonAccess` 校验只能操作自己负责的课时；
- **课时视角**：学员只能取消/查看自己的预约，教练只能确认/完成自己课时的预约。

> **已知缺口（IDOR）**：
> - `GET /finance/installments/detail/{planId}` 虽对 `STUDENT` 开放，但该方法缺少计划归属校验（与 `GET /plan/student/{id}` 的 `studentId` 校验不同）。当前依赖学员只能通过本人计划列表进入，建议后续补充 `planId → studentId` 归属校验。
> - `GET /students/{id}/attachments` 对 `COACH` 开放但仅做角色校验，未校验该教练是否负责该学员（`getByStudentId(id)` 直查），建议后续补充行级过滤。

### 安全相关配置

- **无 Session**：`SessionCreationPolicy.STATELESS`
- **CSRF**：关闭（前后端分离 + JWT）
- **CORS**：`CorsConfig` 允许凭证、任意源模式、常用方法与头
- **未认证 / 无权限**：返回 JSON 体 `R.fail(401/403, ...)`

### Redis 用途

- Token 黑名单（登出）
- `RedisUtils` 亦提供通用 KV；`Constants.RATE_LIMIT_PREFIX` 预留限流前缀（按代码检索实际使用情况）

---

## 开发规范与代码约定

根据现有代码归纳，新代码建议保持一致：

1. **包命名**：`com.drivingschool.<域>.<layer>`，域名与业务一致。
2. **Controller**：`@RestController` + `@RequestMapping` + `@RequiredArgsConstructor` 构造注入；Swagger `@Tag` / `@Operation`。
3. **权限**：敏感写操作使用 `@PreAuthorize`；`Authentication.getPrincipal()` 为 `Long` 类型用户 ID。
4. **入参校验**：DTO 使用 `@Valid` + Jakarta Validation 注解；校验失败由 `GlobalExceptionHandler` 返回 400。
5. **业务异常**：抛出 `BusinessException`，勿直接返回 500 堆栈给前端。
6. **实体**：`@TableName`、`@TableId(type = IdType.ASSIGN_ID)`、逻辑删除字段 `deleted` + `@TableLogic`。
7. **时间类型**：`LocalDateTime` / `LocalDate` / `LocalTime`；接口日期参数常用 `@DateTimeFormat(pattern = "yyyy-MM-dd")`。
8. **分页参数**：多数列表默认 `pageNum=1`、`pageSize=10`。
9. **常量**：跨模块业务规则放在 `Constants`（如每教练最大学员数、科目及格分等）。
10. **不要**在仓库中提交真实数据库密码、JWT 生产密钥。

---

## 构建与打包

```bash
# 完整构建（含测试，当前无测试用例）
mvn clean package

# 跳过测试
mvn clean package -DskipTests
```

产物：`target/driving-school-backend-1.0.0.jar`（Spring Boot 可执行 jar）。

生产部署建议：

- 使用 `prod` profile 并通过环境变量注入密钥与数据库配置
- 前置 Nginx 反向代理并配置 HTTPS
- 头像目录 `avatar.upload-dir` 需持久化或使用对象存储（当前为本地磁盘）

### 并发配置说明（高并发场景优化）

- **数据库连接池**：`application.yml` 中 HikariCP `maximum-pool-size` 为 50、`minimum-idle` 为 10。请确保 MySQL 服务端 `max_connections` 大于连接池上限，否则生产环境可能出现连接被拒（例：`set global max_connections = 200;`）。
- **AI 接口并发限流**：`AiService` 使用全局信号量将同时进行的外部 AI 请求限制为 5 个，超出时同步接口返回繁忙、SSE 发送 `error` 事件，避免外部 AI 服务或 Tomcat 线程被拖垮。
- **并发唯一约束（防双写）**：对四类「多人同时抢一个资源」的场景，通过数据库层兜底杜绝并发脏数据（无需分布式锁）。
  - `lesson`：同一教练/同一车辆/同一学员，同日期同时段各仅允许一条**有效**预约（三个生成列 `active_slot_key`/`active_vehicle_key`/`active_student_key` + 三个唯一索引；取消/删除的记录不占位，可重新预约）
  - `exam_enrollment`：
    - 同一学员同一考试只能报名一次（唯一约束 `uk_student_exam`，防并发重复报名）
    - 同一场考试并发报名不超名额（**悲观锁**：`ExamMapper.selectByIdForUpdate` 对考试行加 `FOR UPDATE` 锁，报名事务串行化后名额统计不再有 TOCTOU 窗口，防不同学员并发抢超员）
  - `check_in`：同一学员同一课时只能签到一次，防并发重复签到
  - `registration`：同一手机号仅允许一条**待审核**报名（生成列 `pending_phone`，驳回后可重新提交）
  - 对应服务中已捕获 `DuplicateKeyException` 并转为友好业务提示（`LessonService.create`、`ExamService.enroll`、`CheckInService.checkIn`、`RegistrationService.submit`）
  - **存量库部署**：全新部署执行 `schema.sql` 即包含全部约束；已上线的库需执行 `src/main/resources/migration/20251226_concurrent_unique.sql`（执行前先运行脚本内的查重 SQL 清理存量重复数据，否则唯一索引会创建失败）
- **其他**：登录/注册接口已按 IP 限流（`RateLimitFilter`，每分钟 10 次）；Redis 未启用时缓存自动降级为本地内存缓存（`CacheConfig`）。

---

## 故障补救计划

本节的目的是：**当某个依赖或某个功能模块崩溃时，能快速判断影响范围、启用兜底并恢复服务**。请先看分级表，再按依赖级/模块级对症处理。

### 故障分级

| 级别 | 定义 | 典型场景 | 响应目标 |
|------|------|---------|---------|
| P0 | 数据不可用或核心链路全挂 | MySQL 宕机；登录/报名主流程故障 | 15 分钟内恢复 |
| P1 | 单模块不可用但有兜底 | AI 服务失效、附件上传失败 | 1 小时内恢复 |
| P2 | 边缘功能降级 | 统计缓存过期、Excel 导出异常 | 4 小时内恢复 |

### 依赖级故障补救

#### MySQL 不可用（P0）
- **表现**：所有读写接口报错；HikariCP 连接池报 `Connection is not available`；`/auth/login` 也失败
- **已有兜底**：无读写降级（单库单实例），`GlobalExceptionHandler` 将异常转 500 友好提示
- **补救**：
  1. 检查 MySQL 进程、磁盘空间、`max_connections`（需大于连接池上限 50）
  2. 恢复后 **无需重启应用**，HikariCP 会自动重连
  3. 若数据损坏：用最近备份恢复；结构按 `schema.sql` + `migration/` 下的迁移脚本重建
- **预防**：定期全量备份 + binlog 增量；可选主从复制

#### Redis 不可用（P1）
- **表现**：登录/报名限流失效；登出后 token 黑名单失效
- **已有兜底**：`RateLimitFilter` 与 `JwtAuthenticationFilter` 均已捕获异常并放行（打 warn 日志），**业务主流程不受影响**
- **补救**：
  1. 恢复 Redis 进程后自动生效，无需重启应用
  2. 注意：黑名单失效期间，已登出的 token 在过期前仍可能有效 → 恢复后如有安全需要可重启应用/清 key
- **预防**：运维监控 Redis 存活

#### AI 服务（DashScope）不可用（P2）
- **表现**：AI 对话报错、SSE 收到 `error` 事件
- **已有兜底**：内置 8 个模型降级链（qwen-plus → qwen-turbo → … → deepseek-r1）+ 信号量并发限流（5），全部失败返回友好错误，**不影响其他功能**
- **补救**：确认 `DASHSCOPE_API_KEY` 有效且额度充足；看日志定位是 Key 失效还是网络问题
- **预防**：Key 通过环境变量注入，失效时日志 `API 调用失败` 可见

#### 本地磁盘（头像/附件）（P1）
- **表现**：上传接口报错、`/avatars/**` 静态资源 404
- **已有兜底**：无自动降级，上传异常直接抛错
- **补救**：检查磁盘空间与 `upload-dir` 目录权限；修复后由前端重传
- **预防**：长期建议迁移对象存储（OSS），需改 `AttachmentService` / `AuthController` 上传逻辑

#### 定时任务失败（P2）
- **表现**：分期逾期未自动标记
- **已有兜底**：`ScheduledTaskConfig` 整体 try-catch，失败只记日志，不影响服务
- **补救**：看日志后人工触发 `InstallmentService.checkOverdue()`；或等待次日 2 点自动重跑（任务无状态累积风险）

### 功能模块故障补救矩阵

列说明：**故障表现**（崩了什么）→ **已有兜底**（当前代码已具备的防护）→ **补救动作**（崩溃后人工处理步骤）。

| 模块 | 依赖 | 故障表现 | 已有兜底 | 补救动作 |
|------|------|---------|---------|---------|
| 认证/登录 `/auth` | MySQL + Redis | 登录失败、token 校验异常 | Redis 挂不阻塞认证；JWT 签名本地校验 | 看 MySQL；确认 `status=0` 未误封；重置密码 |
| 学员管理 `/students` | MySQL | CRUD 报错 | 全局异常转友好提示 | 检查表/字段；看日志定位具体 SQL |
| 教练管理 `/coaches` | MySQL | CRUD 报错 | 同上 | 同上 |
| 车辆管理 `/vehicles` | MySQL | CRUD 报错 | 同上 | 同上 |
| 课程与培训预约 `/courses`、`/lessons` | MySQL | 预约冲突、取消失效 | 三个生成列唯一约束 `uk_active_slot/vehicle/student` + `checkConflict` + `DuplicateKeyException` 捕获 | 先查排重 SQL（迁移脚本中的查重语句）清理脏数据 |
| 考试报名 `/exams` | MySQL | 名额超员、重复报名 | **悲观锁** `selectByIdForUpdate` 防超员 + `uk_student_exam` 防重复报名 | 确认考并行锁；超员则人工核对 `exam_enrollment` 后调整名额 |
| 学时签到 `/check-in` | MySQL | 重复签到 | `uk_lesson_student` 唯一约束 | 核对 `check_in` 数据后人工补录 |
| 财务 `/finance`、分期 | MySQL + 定时任务 | 金额不一致、逾期未标 | 定时任务 try-catch；逾期检查幂等 | 核对 `payment`/`installment_detail` 流水，人工标记逾期 |
| 电子合同 `/contracts` | MySQL | 生成/下载失败 | Excel/PDF 生成异常转友好提示 | 检查模板文件与磁盘 |
| 在线报名 `/registrations` | MySQL + Redis | 重复提交、限流误伤 | `uk_pending_phone` 生成列唯一约束 + IP 限流 | 确认是限流误伤还是重复数据；清理待审核 leftover |
| 通知/提醒 `/notifications`、`/reminders` | MySQL | 列表/状态报错 | 无特殊兜底 | 检查表数据与创建逻辑 |
| 在线刷题 `/practice` | MySQL | 题库/记录报错 | 无特殊兜底 | 检查 `question_bank` 数据完整性 |
| 满意度 `/surveys` | MySQL | 提交/统计报错 | 无特殊兜底 | 同上 |
| 教学视频 `/videos` | MySQL | 列表报错 | 无特殊兜底 | 检查表数据 |
| AI 助手 `/ai` | MySQL + DashScope | 对话失败 | 模型降级链 + 信号量限流 | 确认 Key/额度；全部失败按 P2 处理 |
| 数据统计 `/statistics` | MySQL + 本地缓存 | 数据陈旧 | `@CacheEvict` 在写操作时清理缓存 | 若缓存过期未清，重启清空本地内存缓存即可 |
| 操作日志 `sys_log` | MySQL（异步） | 日志查不到 | `LogAspect` 保存失败只 warn，**不影响主流程** | 单独排查日志表，业务数据不受影响 |

### 通用补救流程

1. **定位**：先用日志定位故障源（`logs/`、控制台），区分「数据库 / Redis / 外部 API / 业务 Bug」
2. **隔离**：单模块故障优先恢复依赖（MySQL/Redis/磁盘），业务模块一般随依赖恢复自动恢复
3. **数据一致性**：涉及报名/预约/签到等唯一约束报错时，先跑对应迁移脚本中的查重 SQL，确认无脏数据
4. **恢复验证**：
   - 登录 + 一个写接口（如更新学员信息）通过
   - 对应模块走一遍「创建 → 查询 → 修改 → 删除」冒烟
   - 涉及并发的模块（预约/报名/签到）用两个账号并发验证
5. **记录**：修复后补充「常见问题」小节，沉淀本轮根因与处理步骤

---

## 测试

- 依赖：`spring-boot-starter-test`、`spring-security-test`（test scope）
- 现状：`src/test/java` 下 **无** 单元/集成测试类
- 本地验证：Swagger UI、Postman，或 `mvn spring-boot:run` 后调用 `/api/auth/login` 与各业务接口

添加测试时建议从 `AuthController`、`StudentService` 等核心路径开始，使用 `@SpringBootTest` + Testcontainers（MySQL/Redis）或嵌入式替代方案。

---

## 常见问题

### 启动报数据库连接失败

- 确认 MySQL 已启动且已执行 `schema.sql`
- 检查 `application-dev.yml` 中 URL、用户名、密码
- URL 需带 `serverTimezone=Asia/Shanghai` 等参数（脚本与 dev 配置已示例）

### 启动报 Redis 连接失败

- 本地启动 Redis，或临时注释/排除 Redis 相关自动配置（**不推荐**长期这样做，登出黑名单依赖 Redis）
- `JwtAuthenticationFilter` 在 Redis 不可用时会跳过黑名单检查并打 warn 日志

### 401 未认证

- 确认请求 URL 包含 `/api` 前缀
- Header：`Authorization: Bearer <token>`（注意 `Bearer` 后有空格）
- Access Token 过期后用 `refreshToken` 调 `/auth/refresh`

### 403 无权限

- 核对用户 `sys_user.role` 与接口 `@PreAuthorize` 要求
- 账号 `status=0` 时登录会被拒绝

### 404 接口或资源不存在

- 确认路径拼写（相对 `/api` 前缀）与请求方法是否正确
- Spring Boot 3.x 中未匹配路径抛 `NoResourceFoundException`，`GlobalExceptionHandler` 统一返回 `404`，不会再出现 500

### 前端日期时间格式提交被拒（400）

- 前端 `el-date-picker` 默认输出 `yyyy-MM-dd HH:mm:ss`（空格分隔），后端已通过 `JacksonConfig` 自定义 `LocalDateTime` 反序列化器同时兼容空格分隔与 ISO 格式，无需前端额外转换
- 若仍出现 400，检查字段是否被 `@NotNull`/`@Past` 等校验拦截（看返回 message）

### Swagger 打不开

- 地址：`http://localhost:8080/api/swagger-ui.html`（不是根路径 `/swagger-ui.html`）
- Security 已放行相关路径

### 前端 Long 精度问题

- 后端已将 `Long` 序列化为字符串，前端按字符串处理 ID 即可

### SQL 日志过多

- dev 环境开启了 `StdOutImpl`；生产 profile 使用 `NoLoggingImpl`

---

## 附录

### 端口与路径

| 项 | 值 |
|----|-----|
| HTTP 端口 | `8080` |
| Context Path | `/api` |
| Swagger | `/api/swagger-ui.html` |

### 业务常量摘录（`Constants`）

| 常量 | 值 | 含义 |
|------|-----|------|
| `MAX_STUDENTS_PER_COACH` | 30 | 每教练学员上限 |
| `MAX_LESSONS_PER_DAY` | 4 | 每日预约上限 |
| `CANCEL_HOURS_BEFORE` | 2 | 取消需提前小时数 |
| `MAX_RETAKE_COUNT` | 5 | 考试补考次数上限 |
| `RETAKE_INTERVAL_DAYS` | 10 | 补考间隔天数 |
| `SUBJECT_1_PASS_SCORE` 等 | 90/80/90/90 | 各科目及格线 |
| `EXAM_FULL_SCORE` | 100 | 考试满分 |

### 枚举与状态码

- 学员状态：`StudentStatus`（待审核、在学、毕业、退学等）
- 课时状态：`LessonStatus`（待确认、已确认、进行中、已完成、已取消）
- 考试报名状态：`ExamEnrollStatus`
- 支付类型/方式：`PaymentType`、`PayMethod`
- 车辆/教练状态：见对应 `enum` 包

具体数值以枚举类与数据库字段注释为准。

---

## 文档缺口说明

以下内容在仓库中 **尚未提供**，本文档无法进一步细化：

| 缺口 | 说明 |
|------|------|
| 自动化测试 | 已覆盖并发敏感核心链路：`ExamServiceTest`（考试报名 7 例）、`LessonServiceTest`（课程预约 6 例），运行 `mvn test` 验证；其余模块测试待补充 |
| CI/CD | 无 GitHub Actions、Jenkinsfile 等 |
| Docker / K8s | 无容器化与编排清单；已暴露 Actuator `liveness` / `readiness` 探针端点（`/api/actuator/health/*`）供容器编排使用 |
| 数据库版本迁移 | 仅 `schema.sql`，无 Flyway/Liquibase |
| 自定义 MyBatis XML | `mapper/` 目录为空，全部为 Plus 注解/Wrapper |
| 生产监控与日志规范 | 已引入 Actuator（`health`/`info` 端点），日志规范仍依赖 `LogAspect` 与默认 SLF4J 输出，未约定统一格式 |

> 项目总览、功能模块与角色权限总表见仓库根目录 [README.md](../README.md)；前端 PC 端说明见 [driving-school-frontend/README.md](../driving-school-frontend/README.md)。

如有上述交付物，建议补充到 `docs/` 或根目录 README 并链接到本文档。

---

*文档生成依据仓库当前源码与配置；变更代码后请同步更新本节相关描述。*