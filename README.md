# Code Run Platform

> 基于 Spring Boot 3 + RabbitMQ + Docker + Vue 3 的分布式多语言在线代码执行平台。支持用户在浏览器中编写代码、提交任务，后端通过 Master-Worker 架构在 Docker 容器中隔离执行，并返回运行结果。

---

## 目录

- [技术栈](#技术栈)
- [前置条件](#前置条件)
- [环境依赖启动](#环境依赖启动)
- [项目结构](#项目结构)
- [后端启动](#后端启动)
- [前端启动](#前端启动)
- [启动验证](#启动验证)
- [环境说明](#环境说明)
- [环境变量配置](#环境变量配置)
- [常见问题与排查](#常见问题与排查)

---

## 技术栈

| 层级 | 技术 |
|------|------|
| 前端 | Vue 3 + TypeScript + Vite + Tailwind CSS v4 + Ant Design Vue + Pinia |
| 后端 | Spring Boot 3 + MyBatis-Plus + Sa-Token + RabbitMQ + Docker Java |
| 数据库 | MySQL 8.0+ |
| 缓存/会话 | Redis 6.0+ |
| 消息队列 | RabbitMQ 3.9+ |
| 容器执行 | Docker + code-runner 镜像 |

---

## 前置条件

在启动项目之前，请确保本地或服务器已安装并运行以下组件。

### 必需软件版本

| 软件 | 推荐版本 | 说明 |
|------|----------|------|
| JDK | 25 | 运行后端 Spring Boot 3.x |
| Maven | 3.9+ | 后端构建（项目已内置 `mvnw` / `mvnw.cmd`） |
| Node.js | 18+ | 运行前端开发服务器 |
| pnpm | 9+ | 前端依赖管理（推荐） |
| MySQL | 8.0+ | 业务数据库 |
| Redis | 6.0+ | 用户会话、验证码限流 |
| RabbitMQ | 3.9+ | 任务消息队列 |
| Docker | 24.0+ | Worker 远程执行代码容器 |

### 验证命令

```bash
java -version
mvn -v
node -v
pnpm -v
mysql --version
redis-cli --version
docker --version
```

---

## 环境依赖启动

按照以下顺序启动基础设施服务：

1. **MySQL**：创建数据库 `db_code_runner`。
2. **Redis**：启动 Redis 服务。
3. **RabbitMQ**：启动 RabbitMQ 服务。
4. **Docker**：确保 Docker Daemon 已启动，并开启远程 API（Worker 需要）。

### 示例（Docker 一键启动）

```bash
docker run -d --name mysql -p 3306:3306 -e MYSQL_ROOT_PASSWORD=root@XH2001! -e MYSQL_DATABASE=db_code_runner mysql:8.0
docker run -d --name redis -p 6379:6379 redis:7
docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3.13-management
```

> 注意：Docker 远程 API 默认不开启，Worker 需要访问 `tcp://host:2375`。本地开发可参考后端 `README.md` 中的 Docker 配置说明。

### 数据库初始化

```bash
cd backend
mysql -u root -p db_code_runner < src/main/resources/mysql/schema.sql
```

---

## 项目结构

```
code-run-platform/
├── backend/          # Spring Boot 后端服务
├── frontend/         # Vue 3 前端应用
├── docker/           # Docker 镜像与编排文件
└── README.md         # 本文件
```

---

## 后端启动

后端分为 **Master**（API 入口，端口 8080）和 **Worker**（代码执行节点，端口 8081+）两个进程。本地开发时需要同时启动。

### 1. 进入后端目录

```bash
cd backend
```

### 2. 使用 Maven 启动 Master

#### macOS / Linux

```bash
./mvnw spring-boot:run -D"spring-boot.run.profiles"=master,dev
```

或使用系统 Maven：

```bash
mvn spring-boot:run -D"spring-boot.run.profiles"=master,dev
```

#### Windows（PowerShell）

```powershell
.\mvnw.cmd spring-boot:run -D"spring-boot.run.profiles"=master,dev
```

#### Windows（CMD）

```cmd
mvnw.cmd spring-boot:run -D"spring-boot.run.profiles"=master,dev
```

### 3. 使用 Maven 启动 Worker

打开第二个终端，执行：

#### macOS / Linux

```bash
./mvnw spring-boot:run -D"spring-boot.run.profiles"=worker,dev -D"spring-boot.run.arguments"=--server.port=8081
```

#### Windows（PowerShell）

```powershell
.\mvnw.cmd spring-boot:run -D"spring-boot.run.profiles"=worker,dev -D"spring-boot.run.arguments"=--server.port=8081
```

#### Windows（CMD）

```cmd
mvnw.cmd spring-boot:run -D"spring-boot.run.profiles"=worker,dev -D"spring-boot.run.arguments"=--server.port=8081
```

### 4. 使用 IDEA 启动（推荐）

创建两个 Spring Boot Run Configuration：

| 名称 | Active profiles | VM options / Program arguments |
|------|----------------|--------------------------------|
| Master | `master,dev` | 无 |
| Worker | `worker,dev` | `--server.port=8081` |

---

## 前端启动

### 1. 进入前端目录

```bash
cd frontend
```

### 2. 安装依赖

```bash
pnpm install
```

### 3. 启动开发服务器

```bash
pnpm dev
```

默认运行在 `http://localhost:5173`，并通过 Vite 代理将 `/api` 转发到 `http://localhost:8080`。

### 4. 生产构建

```bash
pnpm build
```

构建产物输出到 `frontend/dist/`。

---

## 启动验证

全部启动后，可通过以下地址验证：

| 服务 | 地址 | 说明 |
|------|------|------|
| 前端页面 | `http://localhost:5173` | 代码运行平台界面 |
| 后端 API 文档 | `http://localhost:8080/doc.html` | Knife4j / OpenAPI 调试 |
| RabbitMQ 管理 | `http://localhost:15672` | 默认账号 guest/guest（若未修改） |

### 测试代码执行接口

```bash
curl -X POST http://localhost:8080/api/runner/create \
  -H "Content-Type: application/json" \
  -d '{"language":"python","code":"print(\"hello\")","args":[]}'
```

返回 `exeName` 后：

```bash
curl http://localhost:8080/api/runner/result/{exeName}
```

---

## 环境说明

| 环境 | 说明 | 启动方式 |
|------|------|----------|
| **开发环境** | 本地运行，连接本地 MySQL/Redis/RabbitMQ/Docker | `master,dev` / `worker,dev` + `pnpm dev` |
| **测试环境** | 通常复用生产配置但连接测试数据库 | `master,prod` / `worker,prod` + 环境变量 |
| **生产环境** | Docker Compose 部署，使用环境变量覆盖配置 | `docker compose up -d` |

> 注意：当前没有独立的 `test` profile，测试环境通常使用 `prod` profile 并覆盖连接地址。

---

## 环境变量配置

后端和前端均可通过环境变量调整配置。以下是常用变量：

| 变量 | 默认值 | 说明 |
|------|--------|------|
| `RABBITMQ_HOST` | `localhost` | RabbitMQ 地址 |
| `RABBITMQ_PORT` | `5672` | RabbitMQ 端口 |
| `RABBITMQ_USER` | `root` | RabbitMQ 用户名 |
| `RABBITMQ_PASS` | `root@XH2001!` | RabbitMQ 密码 |
| `DB_HOST` | `127.0.0.1` | MySQL 地址 |
| `DB_PORT` | `3306` | MySQL 端口 |
| `DB_NAME` | `db_code_runner` | MySQL 数据库名 |
| `DB_USERNAME` | `root` | MySQL 用户名 |
| `DB_PASSWORD` | `root@XH2001!` | MySQL 密码 |
| `REDIS_HOST` | `127.0.0.1` | Redis 地址 |
| `REDIS_PORT` | `6379` | Redis 端口 |
| `REDIS_PASSWORD` | `root@XH2001!` | Redis 密码 |
| `DOCKER_HOST` | `tcp://172.19.75.227:2375` | Worker 连接的 Docker API |
| `DOCKER_CONTAINER` | `code-runner` | 代码执行容器名 |
| `GEETEST_CAPTCHA_ID` | - | 极验验证码 ID（可选） |
| `GEETEST_CAPTCHA_KEY` | - | 极验验证码 KEY（可选） |

配置环境变量后启动：

```bash
export DB_HOST=192.168.1.10
export REDIS_HOST=192.168.1.10
./mvnw spring-boot:run -D"spring-boot.run.profiles"=master,dev
```

---

## 常见问题与排查

### Q1：启动后端时报 `java.net.UnknownHostException`？

检查 MySQL / Redis / RabbitMQ 地址是否正确，确认服务已启动。本地开发建议使用 `localhost` 或 `127.0.0.1`。

### Q2：Maven 无法下载依赖？

检查 Maven 仓库配置与网络连接，可尝试切换镜像源：

```bash
mvn clean install -U
```

### Q3：前端 `pnpm install` 失败？

检查 Node.js 版本是否 ≥ 18，pnpm 是否 ≥ 9。可尝试：

```bash
pnpm install --shamefully-hoist
```

### Q4：前端提示无法连接后端？

确认 Master 已启动在 `http://localhost:8080`，且 Vite 代理配置正确。检查浏览器控制台是否有 CORS 错误。

### Q5：Worker 启动后没有消费任务？

- 确认 RabbitMQ 队列 `code.task.queue` 已创建。
- 确认 Worker 的 `spring.rabbitmq` 配置正确。
- 检查 Worker 是否能连接 Docker 远程 API。

### Q6：任务状态一直为 `CREATED`？

检查 Worker 是否已启动并正常运行；检查 RabbitMQ 消息队列中是否有堆积消息；检查 Docker 容器是否正常响应。

---

如有问题，请查看 [后端 README](backend/README.md) 或 [前端 README](frontend/README.md)，或联系项目维护者。
