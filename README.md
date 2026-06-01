# Spring Docker Code

基于 Spring Boot + Docker + RabbitMQ 的**分布式多语言在线代码执行引擎**。采用 Master-Worker 架构，一个主服务器接收请求，多台算法执行服务器通过消息队列消费任务，在 Docker 容器中隔离编译/运行代码并返回结果。

## 平台架构

```
                          ┌──────────────┐
                          │    用户端     │
                          └──────┬───────┘
                                 │ HTTP
                                 ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                         Master (端口 8080)                              │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐                 │
│  │ CodeRunCtrl  │  │  TaskCtrl    │  │ TaskProducer │                 │
│  │ POST /create │  │  CRUD /page  │  │  发送任务→MQ  │                 │
│  └──────────────┘  └──────────────┘  └──────┬───────┘                 │
│         │                                    │                         │
│         ▼                                    │                         │
│  ┌──────────────┐                            │                         │
│  │ CodeRunSvc   │────────────────────────────┘                         │
│  │ 创建Task记录  │                                                    │
│  │ 发消息到MQ    │                                                    │
│  └──────────────┘                                                    │
└─────────────────────────────────────────────────────────────────────────┘
         │                                    │
         │ DB                                 │ MQ
         ▼                                    ▼
┌─────────────────┐              ┌─────────────────────────┐
│   PostgreSQL    │              │       RabbitMQ          │
│  (共享数据库)    │              │  Queue: code.task.queue │
│  任务记录/结果   │              │  任务消息分发            │
└────────┬────────┘              └──────────┬──────────────┘
         │                                  │
         │                    ┌─────────────┼─────────────┐
         │                    │             │             │
         ▼                    ▼             ▼             ▼
┌─────────────────────────────────────────────────────────────┐
│                   Worker × N (端口 8081+)                    │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐      │
│  │ TaskConsumer │  │DockerCode    │  │ DockerClient │      │
│  │ 从MQ消费任务  │→│Runner        │→│ 远程Docker API│      │
│  │ 更新DB结果   │  │ 编译+运行    │  │ 容器内执行    │      │
│  └──────────────┘  └──────────────┘  └──────────────┘      │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
                   ┌──────────────────┐
                   │  Code-Runner容器  │
                   │  gcc/g++/java/   │
                   │  python/node/go  │
                   │  nobody用户隔离   │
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

## 支持语言

| 语言 | 标识 | 编译 | 运行 |
|------|------|------|------|
| C | `c` | gcc | ./exe |
| C++ | `cpp` | g++ | ./exe |
| Java | `java` | javac | java Main |
| Python | `python` | - | python3 |
| JavaScript | `javascript` | - | node |
| Rust | `rust` | rustc | ./exe |
| Go | `go` | go build | ./exe |
| C# | `dotnet` | - | dotnet-script |

## 技术栈

- **Java 21** / **Spring Boot 3.5.6**
- **RabbitMQ** — 消息队列，Master-Worker 任务分发
- **Docker Java 3.3.6** — 远程容器管理，代码隔离执行
- **MyBatis-Plus 3.5.7** — ORM
- **PostgreSQL** — 共享存储（`text[]` 原生数组存参数）
- **Redis** — Sa-Token 会话存储
- **Sa-Token 1.40.0** — 鉴权
- **Knife4j 4.5.0** — API 文档
- **commons-compress** — tar 归档拷贝文件到容器

## 项目结构

```
src/main/java/asia/hfh/code/
├── core/                          # 核心库（Worker 专用）
│   ├── DockerExecUtils.java       # 底层Docker操作：tar打包/拷贝/执行/输出收集
│   ├── LanguageConfig.java        # 语言配置枚举：扩展名/编译模板/运行模板/错误关键词
│   └── DockerCodeRunner.java      # 高层编排：拷贝→编译→运行→收集结果 [Profile: worker]
├── controller/                    # API 层（Master 专用）
│   ├── CodeRunController.java     # POST /api/task/create  GET /api/task/result/{exeName} [Profile: master]
│   └── TaskController.java        # 任务CRUD [Profile: master]
├── service/
│   ├── CodeRunService.java        # 代码执行接口
│   ├── TaskService.java           # 任务CRUD接口（Master/Worker 共享）
│   └── impl/
│       ├── CodeRunServiceImpl.java  # Master端：创建任务+发MQ [Profile: master]
│       └── TaskServiceImpl.java     # 任务CRUD实现
├── mq/                            # 消息队列
│   ├── RabbitMQConfig.java        # 队列定义 + JSON序列化
│   ├── TaskMessage.java           # 任务消息DTO
│   ├── TaskProducer.java          # 生产者：Master发送任务 [Profile: master]
│   └── TaskConsumer.java          # 消费者：Worker执行任务 [Profile: worker]
├── entity/
│   └── TaskEntity.java            # 任务表实体
├── bo/
│   └── CreateTaskRequest.java     # 创建任务DTO
├── handler/
│   └── StringListTypeHandler.java # PostgreSQL text[] ↔ List<String>
├── mapper/
│   └── TaskMapper.java
├── config/
│   ├── DockerConfig.java          # Docker客户端连接配置 [Profile: worker]
│   └── MybatisPlusConfig.java     # 分页/自动填充
├── exception/
│   └── ExceptionHandle.java       # 全局异常处理
└── base/
    └── BaseEntity.java            # 公共字段

src/main/resources/
├── application.yml                # 公共配置（RabbitMQ/MyBatis/Sa-Token/Knife4j）
├── application-dev.yml            # 本地开发覆盖（DB/Redis/MQ/Docker 地址）
├── application-master.yml         # Master 专属（端口8080, DB/Redis连接）
├── application-worker.yml         # Worker 专属（端口8081, DB/Redis/Docker连接）
└── application-prod.yml           # 生产环境

docker/
├── Dockerfile                     # 代码运行容器（gcc/g++/java/python/node/go）
├── Dockerfile-app                 # Spring Boot 应用镜像
└── docker-compose.yml             # 分布式部署编排
```

## Profile 说明

| Profile 组合 | 场景 | 说明 |
|-------------|------|------|
| `master,dev` | 本地开发 Master | `dev` 覆盖 DB/Redis/MQ 为本地地址 |
| `worker,dev` | 本地开发 Worker | `dev` 覆盖 DB/Redis/MQ/Docker 为本地地址 |
| `master` | Docker 部署 Master | 从环境变量读取连接信息 |
| `worker` | Docker 部署 Worker | 从环境变量读取连接信息 |

> `dev` 放在后面，Spring Boot 按顺序加载，后加载的覆盖先加载的。

## 快速开始

### 1. 建表

```sql
-- 见 sql/public.sql
CREATE TABLE "public"."code_task" (
    "id"         BIGSERIAL NOT NULL PRIMARY KEY,
    "exe_name"   varchar(100) NOT NULL,
    "language"   varchar(32)  NOT NULL DEFAULT 'c',
    "code"       text         NOT NULL,
    "args"       text[],
    "status"     varchar(20)  NOT NULL DEFAULT 'CREATED',
    "result"     text,
    "created_at" timestamptz(6) DEFAULT now(),
    "updated_at" timestamptz(6) DEFAULT now()
);
```

### 2. 本地开发

**前提条件**：本地运行 PostgreSQL、Redis、RabbitMQ、Docker 代码运行容器。

**终端 1 — 启动 Master（端口 8080）：**

```bash
mvn spring-boot:run -D"spring-boot.run.profiles"=master,dev
```

**终端 2 — 启动 Worker（端口 8081）：**

```bash
mvn spring-boot:run -D"spring-boot.run.profiles"=worker,dev -D"spring-boot.run.arguments"=--server.port=8081
```

**IDEA 配置方式**：创建两个 Spring Boot Run Configuration，Active profiles 分别填 `master,dev` 和 `worker,dev`。

启动成功后访问 http://localhost:8080/doc.html 测试 API。

### 3. Docker Compose 部署

一键启动完整分布式环境（Master + 2 Workers + RabbitMQ + PostgreSQL + Redis + Code-Runner）：

```bash
cd docker
docker compose up -d --build
```

**扩展 Worker 数量：**

```bash
# 启动 3 个 Worker
docker compose up -d --scale worker1=0 --scale worker2=0
docker compose up -d --scale worker1=3
```

**查看日志：**

```bash
docker compose logs -f master
docker compose logs -f worker1
docker compose logs -f worker2
```

**服务清单：**

| 服务 | 端口 | 说明 |
|------|------|------|
| master | 8080 | API 入口，Swagger 文档 |
| worker1 | 8081 | 算法执行节点 1 |
| worker2 | 8081 | 算法执行节点 2 |
| rabbitmq | 5672 / 15672 | 消息队列 / 管理界面 |
| postgres | 5432 | 共享数据库 |
| redis | 6379 | 会话缓存 |
| code-runner | - | 代码运行容器 |

### 4. 环境变量

Docker 部署时通过环境变量配置连接信息：

| 变量 | 说明 | 默认值 |
|------|------|--------|
| `RABBITMQ_HOST` | RabbitMQ 地址 | localhost |
| `RABBITMQ_PORT` | RabbitMQ 端口 | 5672 |
| `RABBITMQ_USER` | RabbitMQ 用户名 | guest |
| `RABBITMQ_PASS` | RabbitMQ 密码 | guest |
| `DB_HOST` | PostgreSQL 地址 | localhost |
| `DB_PORT` | PostgreSQL 端口 | 5432 |
| `DB_NAME` | 数据库名 | db_code_runner |
| `DB_USERNAME` | 数据库用户名 | postgres |
| `DB_PASSWORD` | 数据库密码 | - |
| `REDIS_HOST` | Redis 地址 | localhost |
| `REDIS_PORT` | Redis 端口 | 6379 |
| `REDIS_PASSWORD` | Redis 密码 | - |
| `DOCKER_HOST` | Docker API 地址（Worker） | tcp://host.docker.internal:2375 |
| `DOCKER_TLS_VERIFY` | Docker TLS 验证（Worker） | false |
| `DOCKER_CONTAINER` | 代码运行容器名（Worker） | code-runner |

## API

### 创建任务

```
POST /api/task/create
Content-Type: application/json

{
  "language": "python",
  "code": "print('hello')",
  "args": []
}
```

返回：

```json
{
  "success": true,
  "exeName": "e9e40fcb-ce75-4ee9-be9a-159411ebe3b0",
  "language": "python",
  "message": "任务创建成功，已分发到Worker执行"
}
```

### 查询结果

```
GET /api/task/result/{exeName}
```

返回：

```json
{
  "success": true,
  "exeName": "e9e40fcb-...",
  "language": "python",
  "status": "COMPLETED",
  "result": "hello",
  "createTime": "2026-05-20 23:01:50",
  "updateTime": "2026-05-20 23:01:50"
}
```

`status` 取值：`CREATED` → `RUNNING` → `COMPLETED` / `ERROR`

### 任务 CRUD

```
POST   /task/create          创建任务
PUT    /task/update/{id}     更新任务
DELETE /task/delete/{id}     删除任务
GET    /task/detail/{id}     任务详情
GET    /task/page            分页查询 (pageNum, pageSize)
```

## 新增语言

在 `LanguageConfig` 枚举中加一行即可，零代码改动：

```java
KOTLIN(
    "kotlin", ".kt", false,
    "kotlinc {srcFile} -include-runtime -d {exeFile}.jar",
    "su nobody -s /bin/sh -c 'java -jar {exeFile}.jar {args}'",
    List.of("error:", "ERROR")
),
```

如果语言要求类名与文件名一致（如Java），设置 `useSubDir = true`，系统会自动创建独立子目录。

## 扩展 Worker

Worker 是无状态的，可以水平扩展：

1. **Docker Compose**：修改 `docker-compose.yml` 添加更多 `workerN` 服务
2. **独立部署**：在新机器上运行 `java -jar app.jar --spring.profiles.active=worker`，配置环境变量指向同一个 RabbitMQ 和 PostgreSQL
3. **K8s**：Worker Deployment 可直接 `kubectl scale --replicas=5 deployment/worker`

每个 Worker 自动从 RabbitMQ 消费任务，无需额外配置负载均衡。
