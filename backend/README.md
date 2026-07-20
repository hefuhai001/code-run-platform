# Code Run Platform 后端服务

> 基于 Spring Boot 3 + RabbitMQ + Docker 的分布式多语言在线代码执行引擎。采用 Master-Worker 架构，主节点负责接收请求与任务分发，Worker 节点通过消息队列消费任务，在 Docker 容器中隔离编译并运行代码，最后将结果写回数据库。同时提供用户注册、登录、滑块验证码、邮箱验证码等认证能力。

---

## 目录

- [项目概述](#项目概述)
- [核心功能](#核心功能)
- [技术栈](#技术栈)
- [系统架构](#系统架构)
- [数据模型](#数据模型)
- [项目结构](#项目结构)
- [环境准备](#环境准备)
- [数据库初始化](#数据库初始化)
- [本地开发](#本地开发)
- [API 文档](#api-文档)
- [认证接口说明](#认证接口说明)
- [新增语言](#新增语言)
- [扩展 Worker](#扩展-worker)
- [Docker 部署](#docker-部署)
- [环境变量](#环境变量)
- [常见问题](#常见问题)

---

## 项目概述

Code Run Platform 后端负责：

- 接收前端提交的代码执行任务，生成任务记录并投递到 RabbitMQ。
- Worker 节点消费任务，调用远程 Docker Daemon 在隔离容器中完成编译与运行。
- 任务状态（CREATED → RUNNING → COMPLETED/FAILED）和运行结果统一写入 MySQL。
- 提供用户认证与权限管理，支持普通用户（USER）与管理员（ADMIN）两种角色。
- 所有表主键使用雪花 ID，后端返回前端时通过 Jackson 序列化为字符串，避免 JavaScript 大整数精度丢失。

## 核心功能

- **多语言代码执行**：支持 C、C++、Java、Python、JavaScript、Rust、Go、C#（dotnet）等。
- **Docker 隔离运行**：每个任务在独立容器中执行，保证安全与资源隔离。
- **Master-Worker 分布式架构**：通过 RabbitMQ 分发任务，Worker 可水平扩展。
- **用户认证**：支持用户名/邮箱 + 密码登录、邮箱验证码登录。
- **滑块验证码**：后端基于 Java 2D 生成滑块拼图，完成验证后才允许发送邮件验证码。
- **邮箱验证码**：基于 Spring Mail 发送 6 位验证码，Redis 5 分钟过期，60 秒发送频率限制。
- **统一返回与全局异常**：所有接口返回 `Result<T>` 结构，异常由全局处理器统一处理。
- **API 文档**：集成 Knife4j（OpenAPI 3），访问 `/doc.html` 即可在线调试。

## 技术栈

| 技术 | 版本 | 说明 |
|------|------|------|
| Java | 25 | JDK 版本 |
| Spring Boot | 3.5.14 | 主框架 |
| Spring AMQP | - | RabbitMQ 集成 |
| Spring Mail | - | 邮件发送 |
| Spring Security Crypto | - | 密码加密（BCrypt） |
| MyBatis-Plus | 3.5.7 | ORM 框架 |
| MySQL | 8.x | 业务数据库 |
| Redis | 6.x+ | Sa-Token 会话缓存、验证码限流 |
| RabbitMQ | 3.x+ | 任务队列 |
| Sa-Token | 1.40.0 | 登录态与权限校验 |
| Docker Java | 3.3.6 | 远程 Docker API 调用 |
| Knife4j | 4.5.0 | API 文档 |
| Lombok | - | 简化代码 |
| Maven | 3.9+ | 构建工具 |

## 系统架构

```
                          ┌──────────────┐
                          │    前端页面    │
                          └──────┬───────┘
                                 │ HTTP
                                 ▼
┌─────────────────────────────────────────────────────────────────┐
│                      Master（端口 8080）                          │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐           │
│  │AuthController│  │CodeRunCtrl   │  │TaskCtrl      │           │
│  │登录/注册/验证码│  │POST /runner/create│  │CRUD /runner/page   │           │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘           │
│         │                 │                 │                    │
│         ▼                 │                 │                    │
│  ┌──────────────┐          │                 │                    │
│  │User/Captcha  │          │                 │                    │
│  │Service       │          │                 │                    │
│  └──────────────┘          │                 │                    │
│         │                  │                 │                    │
│         │ Sa-Token         │                 │                    │
│         ▼                  │                 │                    │
│  ┌──────────────┐         │                 │                    │
│  │ Redis        │         │                 │                    │
│  │ 会话/权限    │          │                 │                    │
│  └──────────────┘         │                 │                    │
│                            │                 │                    │
│  ┌─────────────────────────┴─────────────────┘                    │
│  │ CodeRunService：创建任务记录 + 发送 MQ 消息                    │
│  └────────────────────────────────────────────────────────────────│
└─────────────────────────────────────────────────────────────────┘
         │                                    │
         │ DB                                 │ MQ
         ▼                                    ▼
┌─────────────────┐              ┌─────────────────────────┐
│      MySQL      │              │       RabbitMQ          │
│  user / code_task│              │  Queue: code.task.queue │
└────────┬────────┘              └──────────┬──────────────┘
         │                                  │
         │                    ┌─────────────┼─────────────┐
         │                    │             │             │
         ▼                    ▼             ▼             ▼
┌─────────────────────────────────────────────────────────────┐
│                   Worker × N（端口 8081+）                     │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐      │
│  │ TaskConsumer │  │DockerCode    │  │ DockerClient │      │
│  │ 消费 MQ 消息  │→│Runner        │→│ 远程 Docker  │      │
│  │ 更新 DB 结果 │  │ 编译+运行    │  │ 容器执行     │      │
│  └──────────────┘  └──────────────┘  └──────────────┘      │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
                   ┌──────────────────┐
                   │  Code-Runner 容器 │
                   │ gcc/g++/java/    │
                   │ python/node/go   │
                   │ nobody 用户隔离  │
                   └──────────────────┘
```

## 数据流

```
  用户                Master               RabbitMQ            Worker              PostgreSQL
   │                    │                     │                   │                     │
   │ POST /create       │                     │                   │                     │
   │───────────────────>│                     │                   │                     │
   │                    │ INSERT task          │                   │                     │
   │                    │ (status=CREATED)     │                   │                     │
   │                    │─────────────────────────────────────────────────────────────>│
   │                    │                     │                   │                     │
   │                    │ send TaskMessage    │                   │                     │
   │                    │────────────────────>│                   │                     │
   │  {exeName, ...}    │                     │                   │                     │
   │<───────────────────│                     │                   │                     │
   │                    │                     │  consume message  │                     │
   │                    │                     │──────────────────>│                     │
   │                    │                     │                   │ UPDATE status       │
   │                    │                     │                   │ =RUNNING            │
   │                    │                     │                   │────────────────────>│
   │                    │                     │                   │                     │
   │                    │                     │                   │ Docker exec code    │
   │                    │                     │                   │ (compile + run)     │
   │                    │                     │                   │                     │
   │                    │                     │                   │ UPDATE result       │
   │                    │                     │                   │ status=COMPLETED    │
   │                    │                     │                   │────────────────────>│
   │                    │                     │                   │                     │
   │ GET /result/{name} │                     │                   │                     │
   │───────────────────>│                     │                   │                     │
   │                    │ SELECT task         │                   │                     │
   │                    │─────────────────────────────────────────────────────────────>│
   │  {status, result}  │                     │                   │                     │
   │<───────────────────│                     │                   │                     │
```

## 数据模型

### 用户表 `user`

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 雪花 ID，主键 |
| username | VARCHAR(32) | 用户名，唯一 |
| email | VARCHAR(64) | 邮箱，唯一 |
| password | VARCHAR(128) | BCrypt 加密后的密码 |
| nickname | VARCHAR(32) | 昵称 |
| avatar | VARCHAR(255) | 头像 URL |
| role | VARCHAR(16) | 角色：ADMIN / USER |
| status | TINYINT | 状态：1 正常，0 禁用 |
| email_verified | TINYINT | 邮箱是否已验证：1 是，0 否 |
| created_at | DATETIME | 创建时间 |
| updated_at | DATETIME | 更新时间 |

### 代码任务表 `code_task`

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 自增主键 |
| user_id | BIGINT | 提交用户 ID（雪花 ID） |
| exe_name | VARCHAR(100) | 任务执行名（UUID） |
| language | VARCHAR(32) | 语言标识：c/cpp/java/python/javascript/rust/go/dotnet |
| code | TEXT | 源代码 |
| args | JSON | 命令行参数列表 |
| status | VARCHAR(20) | CREATED / RUNNING / COMPLETED / FAILED |
| result | TEXT | 运行输出结果 |
| created_at | DATETIME | 创建时间 |
| updated_at | DATETIME | 更新时间 |

## 项目结构

```
backend/
├── src/main/java/com/hfh/api/
│   ├── ApiApplication.java                 # 启动类
│   ├── base/
│   │   └── BaseEntity.java                   # 公共实体字段
│   ├── common/
│   │   └── Result.java                       # 统一返回封装
│   ├── config/
│   │   ├── MybatisPlusConfig.java            # 雪花 ID 生成器
│   │   ├── JacksonConfig.java                # Long 序列化为字符串
│   │   ├── SaTokenConfig.java                # Sa-Token 配置
│   │   ├── SaTokenInterceptorConfig.java       # 接口鉴权拦截
│   │   └── DockerConfig.java                 # Docker 客户端配置
│   ├── exception/
│   │   └── ExceptionHandle.java              # 全局异常处理
│   ├── handler/
│   │   └── StringListTypeHandler.java        # MySQL JSON 类型转换
│   ├── modules/auth/
│   │   ├── controller/AuthController.java    # 登录、注册、用户信息
│   │   ├── controller/CaptchaController.java # 滑块验证码、邮箱验证码
│   │   ├── dto/
│   │   ├── entity/User.java
│   │   ├── mapper/UserMapper.java
│   │   └── service/
│   │       ├── CaptchaService.java           # 滑块/邮箱验证码逻辑
│   │       └── impl/UserServiceImpl.java
│   └── modules/runner/
│       ├── controller/
│       │   ├── CodeRunController.java        # 创建任务 / 查询结果
│       │   └── TaskController.java           # 任务 CRUD
│       ├── bo/CreateTaskRequest.java
│       ├── entity/TaskEntity.java
│       ├── mapper/TaskMapper.java
│       ├── service/
│       │   ├── CodeRunService.java
│       │   ├── TaskService.java
│       │   └── impl/
│       ├── mq/                               # RabbitMQ 配置、消息 DTO、生产/消费者
│       │   ├── RabbitMQConfig.java
│       │   ├── TaskMessage.java
│       │   ├── TaskProducer.java
│       │   └── TaskConsumer.java
│       ├── core/                             # Worker 执行核心
│       │   ├── DockerCodeRunner.java
│       │   ├── DockerExecUtils.java
│       │   └── LanguageConfig.java
│       └── worker/WorkerHeartbeat.java       # Worker 心跳
├── src/main/resources/
│   ├── application.yml                       # 公共配置
│   ├── application-dev.yml                   # 本地开发配置
│   ├── application-master.yml                # Master 生产配置
│   ├── application-worker.yml                # Worker 生产配置
│   ├── application-prod.yml                  # 生产通用配置
│   └── mysql/schema.sql                      # 数据库建表脚本
├── docker/                                   # Docker 镜像与编排文件
│   ├── Dockerfile
│   ├── Dockerfile-app
│   └── docker-compose.yml
└── pom.xml
```

## 环境准备

### 必须组件

| 组件 | 版本 | 说明 |
|------|------|------|
| JDK | 25 | 运行 Spring Boot 3.x |
| Maven | 3.9+ | 构建与依赖管理 |
| MySQL | 8.0+ | 业务数据库 |
| Redis | 6.0+ | Sa-Token 会话、验证码限流 |
| RabbitMQ | 3.9+ | 任务队列 |
| Docker | 24.0+ | Worker 远程执行代码 |
| code-runner 镜像 | - | 代码运行容器，详见 `docker/Dockerfile` |

### 可选工具

- Knife4j / OpenAPI 文档：无需额外安装，启动后访问 `/doc.html`。

## 数据库初始化

1. 创建数据库（默认 `db_code_runner`）。
2. 执行建表脚本：

```bash
mysql -u root -p db_code_runner < backend/src/main/resources/mysql/schema.sql
```

脚本包含 `user` 表和 `code_task` 表。

## 本地开发

### 启动 Master（API 入口，端口 8080）

```bash
cd backend
mvn spring-boot:run -D"spring-boot.run.profiles"=master,dev
```

### 启动 Worker（代码执行节点，端口 8081）

```bash
cd backend
mvn spring-boot:run -D"spring-boot.run.profiles"=worker,dev -D"spring-boot.run.arguments"=--server.port=8081
```

### IDEA 运行配置

创建两个 Spring Boot Run Configuration：

| 名称 | Active profiles | VM options / Program arguments |
|------|----------------|--------------------------------|
| MasterApplication | `master,dev` | - |
| WorkerApplication | `worker,dev` | `--server.port=8081` |

### 启动验证

- 访问 API 文档：`http://localhost:8080/doc.html`
- 测试代码执行：`POST /api/runner/create`
- 查询执行结果：`GET /api/runner/result/{exeName}`

## API 文档

项目集成 Knife4j（OpenAPI 3），启动后访问：

```
http://localhost:8080/doc.html
```

所有接口均可在线调试，认证接口需要在登录后使用浏览器 Cookie 或请求头 `satoken` 携带 Sa-Token。

## 认证接口说明

### 用户注册

```http
POST /api/auth/register
Content-Type: application/json

{
  "username": "alice",
  "email": "alice@example.com",
  "password": "123456",
  "code": "123456"
}
```

### 密码登录

```http
POST /api/auth/login
Content-Type: application/json

{
  "account": "alice",
  "password": "123456",
  "type": "password"
}
```

### 邮箱验证码登录

```http
POST /api/auth/login
Content-Type: application/json

{
  "account": "alice@example.com",
  "code": "123456",
  "type": "email_code"
}
```

### 获取滑块验证码

```http
GET /api/captcha/slider
```

返回背景图、滑块图、滑块 Y 坐标和 token。

### 校验滑块位置

```http
POST /api/captcha/slider/verify
Content-Type: application/json

{
  "token": "...",
  "position": 120
}
```

成功返回 `verifiedToken`，用于发送邮件验证码。

### 发送邮箱验证码

```http
POST /api/captcha/email/send
Content-Type: application/json

{
  "email": "alice@example.com",
  "captchaToken": "..."
}
```

### 获取当前用户信息

```http
GET /api/auth/info
satoken: {token}
```

### 登出

```http
POST /api/auth/logout
satoken: {token}
```

## 新增语言

在 `LanguageConfig` 枚举中增加对应语言配置即可，通常无需改动其他代码。

示例：

```java
KOTLIN(
    "kotlin", ".kt", false,
    "kotlinc {srcFile} -include-runtime -d {exeFile}.jar",
    "su nobody -s /bin/sh -c 'java -jar {exeFile}.jar {args}'",
    List.of("error:", "ERROR")
),
```

若语言要求类名与文件名一致（如 Java），设置 `useSubDir = true`，系统会自动创建独立子目录运行。

## 扩展 Worker

Worker 为无状态节点，可水平扩展：

1. **Docker Compose**：修改 `docker/docker-compose.yml` 增加更多 `workerN` 服务。
2. **独立部署**：在新机器运行：

```bash
java -jar backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=worker
```

配置环境变量指向同一套 RabbitMQ、MySQL、Redis 和 Docker Daemon。

3. **Kubernetes**：Worker Deployment 可通过 HPA 自动扩缩容。

## Docker 部署

```bash
cd docker
docker compose up -d --build
```

扩展 Worker 数量：

```bash
docker compose up -d --scale worker=3
```

查看日志：

```bash
docker compose logs -f master
docker compose logs -f worker
```

## 环境变量

Docker 或生产部署时可通过环境变量覆盖配置：

| 变量 | 说明 | 默认值 |
|------|------|--------|
| `RABBITMQ_HOST` | RabbitMQ 地址 | localhost |
| `RABBITMQ_PORT` | RabbitMQ 端口 | 5672 |
| `RABBITMQ_USER` | RabbitMQ 用户名 | root |
| `RABBITMQ_PASS` | RabbitMQ 密码 | root@XH2001! |
| `DB_HOST` | MySQL 地址 | 127.0.0.1 |
| `DB_PORT` | MySQL 端口 | 3306 |
| `DB_NAME` | 数据库名 | db_code_runner |
| `DB_USERNAME` | 数据库用户名 | root |
| `DB_PASSWORD` | 数据库密码 | root@XH2001! |
| `REDIS_HOST` | Redis 地址 | 127.0.0.1 |
| `REDIS_PORT` | Redis 端口 | 6379 |
| `REDIS_PASSWORD` | Redis 密码 | root@XH2001! |
| `DOCKER_HOST` | Docker API 地址（Worker） | tcp://172.19.75.227:2375 |
| `DOCKER_TLS_VERIFY` | Docker TLS 验证（Worker） | false |
| `DOCKER_CONTAINER` | 代码运行容器名（Worker） | code-runner |
| `GEETEST_CAPTCHA_ID` | 极验验证码 ID | - |
| `GEETEST_CAPTCHA_KEY` | 极验验证码 KEY | - |

## 常见问题

### Q1：启动时报 MySQL 连接失败？

检查 `application-dev.yml` 中的数据库地址、端口、用户名密码是否正确，确认 MySQL 已运行且数据库 `db_code_runner` 已创建。

### Q2：RabbitMQ 连接被拒绝？

确认 RabbitMQ 已启动，并检查虚拟主机、用户名密码、端口（默认 5672）。

### Q3：Worker 无法连接 Docker？

确认 Docker Daemon 已开启远程 API（如 `tcp://host:2375`），且 `application-dev.yml` 中 `docker.host` 配置正确。生产环境建议配置 TLS 证书。

### Q4：任务一直显示 CREATED？

检查 Worker 是否已启动并消费队列；检查 RabbitMQ 中 `code.task.queue` 队列是否存在；检查 Worker 是否能连接 Docker 和 MySQL。

### Q5：登录态在前端刷新后丢失？

后端使用 Sa-Token + Redis 管理会话，前端使用 `pinia-plugin-persistedstate` 持久化 `token`，刷新后请求头携带 `satoken` 即可恢复登录态。

### Q6：前端收到的大整数 ID 精度丢失？

已在 `JacksonConfig` 中配置 `Long` 和 `BigInteger` 序列化为字符串，确保前端 JavaScript 不会丢失精度。

---

如有问题，请联系项目维护者或提交 Issue。
