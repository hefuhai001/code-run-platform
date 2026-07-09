# 多模块改造与前端开发设计文档

## 1. 背景与目标

当前 `code-run-platform` 是一个单模块 Spring Boot 应用，通过 `master` / `worker` 两个 Spring Profile 分别承担 HTTP API 入口和代码执行 Worker 的角色。随着功能扩展，单模块结构导致 Master 与 Worker 的代码、依赖和构建产物混在一起，不利于独立部署和维护。

本次改造目标：
- 将后端拆分为职责清晰的多模块 Maven 项目。
- 新增基于 Vue3 的前端应用，提供登录注册、代码编写和代码运行功能。
- 引入 OAuth2 第三方登录（GitHub / Gitee），同时保留用户名/密码登录作为备用。
- 保持现有代码执行核心流程不变，降低改造风险。

## 2. 模块拆分方案

采用 **按角色拆分** 方案，结构如下：

```
code-run-platform/                 # parent POM（聚合与依赖管理）
├── code-run-common/               # 公共实体、DTO、工具类、类型处理器
├── code-run-api/                  # 对外暴露的 API 接口与 Feign 接口
├── code-run-master/               # HTTP API 入口，独立可执行 JAR
├── code-run-worker/               # RabbitMQ 消费者 + Docker 代码执行，独立可执行 JAR
└── code-run-web/                  # Vite + Vue3 前端，pnpm 管理
```

### 2.1 各模块职责

| 模块 | 职责 | 依赖 |
|---|---|---|
| `code-run-common` | 公共实体（`TaskEntity`、`UserEntity`）、MQ DTO（`TaskMessage`）、工具类、MyBatis 类型处理器 | 无 |
| `code-run-api` | 对外 API 接口定义，供前端或其他服务调用；可扩展为 Feign 接口 | `code-run-common` |
| `code-run-master` | 实现 `code-run-api` 中的接口；处理 HTTP 请求、用户认证、任务分发 | `code-run-common`, `code-run-api` |
| `code-run-worker` | 消费 RabbitMQ 消息，调用 Docker 执行代码，回写执行结果 | `code-run-common` |
| `code-run-web` | 用户界面：登录注册、代码编辑、任务历史、运行结果展示 | 无（独立前端） |

### 2.2 包名规划

统一使用 `asia.hfh.code.*` 作为根包名，各模块子包按职责划分：
- `asia.hfh.code.common.*`
- `asia.hfh.code.api.*`
- `asia.hfh.code.master.*`
- `asia.hfh.code.worker.*`

## 3. 技术栈

### 3.1 后端

- Java 21
- Spring Boot 3.5.6
- Spring AMQP（RabbitMQ）
- MyBatis-Plus 3.5.7
- PostgreSQL 14+
- Redis（Sa-Token 持久化）
- Sa-Token 1.40.0（认证鉴权）
- Docker Java 3.3.6
- Knife4j / SpringDoc（API 文档）

### 3.2 前端

- pnpm 9+
- Vite 6+
- Vue 3 + Vue Router + Pinia
- TailwindCSS 4
- CodeMirror 6
- Axios

## 4. 数据库变更

### 4.1 新增用户表

```sql
CREATE TABLE IF NOT EXISTS sys_user (
    id              BIGSERIAL PRIMARY KEY,
    username        VARCHAR(64) UNIQUE,
    password_hash   VARCHAR(128),
    nickname        VARCHAR(64),
    avatar_url      VARCHAR(256),
    oauth_provider  VARCHAR(32),   -- github / gitee
    oauth_open_id   VARCHAR(128),
    created_at      TIMESTAMPTZ DEFAULT NOW(),
    updated_at      TIMESTAMPTZ DEFAULT NOW()
);

COMMENT ON TABLE sys_user IS '系统用户表';
```

### 4.2 任务表扩展

在现有 `code_task` 表上增加 `user_id` 字段，用于关联任务归属：

```sql
ALTER TABLE code_task
    ADD COLUMN user_id BIGINT REFERENCES sys_user(id);

CREATE INDEX idx_code_task_user_id ON code_task(user_id);
```

## 5. 后端 API 设计

### 5.1 认证模块

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/auth/register` | 用户名/密码注册 |
| POST | `/api/auth/login` | 用户名/密码登录 |
| POST | `/api/auth/logout` | 登出 |
| GET  | `/api/auth/user-info` | 获取当前登录用户信息 |

### 5.2 OAuth 模块

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/oauth/{provider}/authorize` | 获取第三方授权 URL（provider: github / gitee） |
| POST | `/api/oauth/{provider}/callback` | 第三方回调，交换 code 并登录 |

### 5.3 任务模块

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/task/create` | 创建并运行代码（需登录） |
| GET  | `/api/task/result/{exeName}` | 查询任务执行结果 |
| GET  | `/api/task/page` | 当前用户任务历史分页 |
| GET  | `/api/task/detail/{id}` | 任务详情 |

### 5.4 鉴权规则

- `/api/auth/**`、`/api/oauth/**`、API 文档路径 允许匿名访问。
- `/api/task/create`、`/api/task/page`、`/api/task/detail/**` 需要登录。
- `/api/task/result/{exeName}` 允许任务创建者或公开查询（首期按创建者限制）。

## 6. 前端设计

### 6.1 页面路由

| 路由 | 页面 | 登录要求 |
|---|---|---|
| `/` 或 `/landing` | Landing 首页 | 否 |
| `/login` | 登录/注册页 | 否 |
| `/oauth/callback` | OAuth 回调处理页 | 否 |
| `/workbench` | 代码编辑运行工作台 | 是 |
| `/history` | 任务历史列表 | 是 |
| `/task/:exeName` | 任务详情 | 是 |
| `/profile` | 个人信息 | 是 |

### 6.2 工作台布局

工作台是核心页面，采用三栏/上下布局：

- **左侧边栏**：语言选择下拉框、命令行参数输入、运行按钮、代码模板选择。
- **中间主区域**：CodeMirror 6 代码编辑器，支持语法高亮（按语言动态切换 language mode）。
- **底部/右侧面板**：运行状态（CREATED / RUNNING / COMPLETED / ERROR）、标准输出/错误输出、执行时间。

### 6.3 登录页

- 提供用户名/密码登录和注册 Tab 切换。
- 提供 "GitHub 登录"、"Gitee 登录" 按钮。
- OAuth 授权通过新窗口或当前页跳转完成，回调页负责与后端交互并写入登录态。

## 7. OAuth 登录流程

以 GitHub 为例：

1. 前端点击 "GitHub 登录"。
2. 调用 `GET /api/oauth/github/authorize`，后端返回 GitHub 授权 URL。
3. 前端跳转至 GitHub 授权页。
4. GitHub 授权完成后，回调到前端 `/oauth/callback?code=xxx&provider=github`。
5. 前端将 `code` 和 `provider` 发送给 `POST /api/oauth/github/callback`。
6. 后端用 `code` 换取 `access_token`，再调用 GitHub API 获取用户公开信息。
7. 后端根据 `oauth_provider` + `oauth_open_id` 查找或创建 `sys_user` 记录。
8. 后端调用 Sa-Token 登录，返回 token 给前端。
9. 前端保存 token，跳转至 `/workbench`。

Gitee 流程与 GitHub 完全一致，仅授权 URL 和 API 地址不同。

## 8. 部署与运行方式

### 8.1 Maven 构建

```bash
mvn clean package -DskipTests
```

构建产物：
- `code-run-master/target/code-run-master-1.0.0.jar`
- `code-run-worker/target/code-run-worker-1.0.0.jar`

### 8.2 本地开发

- **Master**：`mvn spring-boot:run -pl code-run-master -Dspring-boot.run.profiles=master,dev`
- **Worker**：`mvn spring-boot:run -pl code-run-worker -Dspring-boot.run.profiles=worker,dev`
- **Web**：`cd code-run-web && pnpm install && pnpm dev`

### 8.3 Docker Compose 全栈

更新 `docker/docker-compose.yml`：
- 新增 `code-run-web` 服务。
- 开发模式下挂载前端源码，使用 `pnpm dev`。
- 生产模式下先执行 `pnpm build`，再通过 Nginx 镜像提供静态服务。

## 9. 关键决策与约束

1. **保留现有 profile 机制**：Master 与 Worker 仍通过 profile 加载各自配置，但代码已物理拆分到不同模块。
2. **不改动核心执行逻辑**：`DockerCodeRunner`、`DockerExecUtils`、`LanguageConfig` 等核心类迁移到 `code-run-common` 或 `code-run-worker`，保持行为不变。
3. **前端与后端独立构建**：前端不通过 Maven 插件编译，保持 pnpm 原生工作流；CI/CD 中可分步构建。
4. **OAuth 本地回调**：本地开发时 GitHub / Gitee OAuth App 的回调地址配置为 `http://localhost:5173/oauth/callback`（前端 dev server 默认端口）。

## 10. 风险与后续可扩展点

- **OAuth App 注册**：用户需要自行在 GitHub / Gitee 注册 OAuth App 并配置 `client-id` / `client-secret`。
- **多 Worker 扩展**：当前 MQ 消费者模型天然支持多 Worker 水平扩展，无需额外改动。
- **前端语法高亮语言包**：CodeMirror 6 的语言包需要按需引入，新增语言时同步安装对应 language package。
