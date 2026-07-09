# 后端多模块改造与用户认证实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将单模块 Spring Boot 应用改造为 `common/api/master/worker` 多模块项目，并新增用户认证（账号密码 + GitHub/Gitee OAuth）能力，为前端对接提供 API 基础。

**Architecture:** 按角色拆分模块：`common` 存放共享实体与核心执行逻辑；`api` 定义服务接口；`master` 提供 HTTP API 与认证；`worker` 消费 MQ 并在 Docker 中执行代码。认证基于 Sa-Token，OAuth 通过后端代理换取 token 并创建/绑定用户。

**Tech Stack:** Java 21, Spring Boot 3.5.6, Maven, PostgreSQL, MyBatis-Plus, RabbitMQ, Sa-Token, Docker Java.

---

## File Structure

改造后后端文件结构：

```
code-run-platform/
├── pom.xml                                    # parent POM
├── code-run-common/
│   ├── pom.xml
│   └── src/main/java/asia/hfh/code/common/
│       ├── ApiApplication.java                # 临时保留，后续删除
│       ├── base/BaseEntity.java
│       ├── bo/CreateTaskRequest.java
│       ├── config/MybatisPlusConfig.java
│       ├── config/RabbitMQConfig.java
│       ├── core/DockerCodeRunner.java
│       ├── core/DockerExecUtils.java
│       ├── core/LanguageConfig.java
│       ├── entity/TaskEntity.java
│       ├── entity/UserEntity.java
│       ├── exception/ExceptionHandle.java
│       ├── handler/StringListTypeHandler.java
│       ├── mapper/TaskMapper.java
│       ├── mapper/UserMapper.java
│       ├── mq/TaskMessage.java
│       └── service/CodeRunService.java
│       └── service/TaskService.java
│   └── src/main/resources/mapper/TaskMapper.xml
├── code-run-api/
│   ├── pom.xml
│   └── src/main/java/asia/hfh/code/api/
│       └── (本阶段保持空或仅放未来 Feign 接口)
├── code-run-master/
│   ├── pom.xml
│   └── src/main/java/asia/hfh/code/master/
│       ├── MasterApplication.java
│       ├── controller/AuthController.java
│       ├── controller/CodeRunController.java
│       ├── controller/OAuthController.java
│       ├── controller/TaskController.java
│       ├── mq/TaskProducer.java
│       ├── service/impl/AuthServiceImpl.java
│       ├── service/impl/CodeRunServiceImpl.java
│       ├── service/impl/OAuthServiceImpl.java
│       └── service/impl/TaskServiceImpl.java
│   └── src/main/resources/
│       ├── application.yml
│       ├── application-master.yml
│       ├── application-dev.yml
│       └── application-prod.yml
├── code-run-worker/
│   ├── pom.xml
│   └── src/main/java/asia/hfh/code/worker/
│       ├── WorkerApplication.java
│       ├── config/DockerConfig.java
│       └── mq/TaskConsumer.java
│   └── src/main/resources/
│       ├── application.yml
│       ├── application-worker.yml
│       ├── application-dev.yml
│       └── application-prod.yml
└── sql/
    └── public.sql
```

> **说明：** `api` 模块本期主要承担接口契约的角色；Controller 直接在 `master` 中实现，`api` 保持轻量，未来可扩展 Feign 客户端。

---

## Task 1: 创建 Parent POM

**Files:**
- Modify: `pom.xml`

- [ ] **Step 1: 将根 `pom.xml` 改为 parent POM**

将当前单模块 `pom.xml` 改造为聚合 parent，`<packaging>` 改为 `pom`，添加 `<modules>` 和统一依赖管理。

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.5.6</version>
        <relativePath/>
    </parent>

    <groupId>asia.hfh.code</groupId>
    <artifactId>code-run-platform</artifactId>
    <version>1.0.0</version>
    <packaging>pom</packaging>
    <name>code-run-platform</name>
    <description>Distributed online code execution platform</description>

    <properties>
        <java.version>21</java.version>
        <mybatis-plus.version>3.5.7</mybatis-plus.version>
        <sa-token.version>1.40.0</sa-token.version>
        <docker-java.version>3.3.6</docker-java.version>
        <knife4j.version>4.5.0</knife4j.version>
    </properties>

    <modules>
        <module>code-run-common</module>
        <module>code-run-api</module>
        <module>code-run-master</module>
        <module>code-run-worker</module>
    </modules>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>asia.hfh.code</groupId>
                <artifactId>code-run-common</artifactId>
                <version>${project.version}</version>
            </dependency>
            <dependency>
                <groupId>asia.hfh.code</groupId>
                <artifactId>code-run-api</artifactId>
                <version>${project.version}</version>
            </dependency>
            <dependency>
                <groupId>com.baomidou</groupId>
                <artifactId>mybatis-plus-spring-boot3-starter</artifactId>
                <version>${mybatis-plus.version}</version>
            </dependency>
            <dependency>
                <groupId>com.baomidou</groupId>
                <artifactId>mybatis-plus-generator</artifactId>
                <version>${mybatis-plus.version}</version>
            </dependency>
            <dependency>
                <groupId>cn.dev33</groupId>
                <artifactId>sa-token-spring-boot3-starter</artifactId>
                <version>${sa-token.version}</version>
            </dependency>
            <dependency>
                <groupId>cn.dev33</groupId>
                <artifactId>sa-token-redis-jackson</artifactId>
                <version>${sa-token.version}</version>
            </dependency>
            <dependency>
                <groupId>com.github.docker-java</groupId>
                <artifactId>docker-java-core</artifactId>
                <version>${docker-java.version}</version>
            </dependency>
            <dependency>
                <groupId>com.github.docker-java</groupId>
                <artifactId>docker-java-transport-httpclient5</artifactId>
                <version>${docker-java.version}</version>
            </dependency>
            <dependency>
                <groupId>com.github.xiaoymin</groupId>
                <artifactId>knife4j-openapi3-jakarta-spring-boot-starter</artifactId>
                <version>${knife4j.version}</version>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <build>
        <pluginManagement>
            <plugins>
                <plugin>
                    <groupId>org.springframework.boot</groupId>
                    <artifactId>spring-boot-maven-plugin</artifactId>
                    <configuration>
                        <excludes>
                            <exclude>
                                <groupId>org.projectlombok</groupId>
                                <artifactId>lombok</artifactId>
                            </exclude>
                        </excludes>
                    </configuration>
                </plugin>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-compiler-plugin</artifactId>
                    <configuration>
                        <annotationProcessorPaths>
                            <path>
                                <groupId>org.projectlombok</groupId>
                                <artifactId>lombok</artifactId>
                                <version>${lombok.version}</version>
                            </path>
                        </annotationProcessorPaths>
                    </configuration>
                </plugin>
            </plugins>
        </pluginManagement>
    </build>
</project>
```

- [ ] **Step 2: 验证 parent POM 无语法错误**

Run: `mvn -N validate`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```bash
git add pom.xml
git commit -m "build: 将根 pom 改为多模块 parent POM"
```

---

## Task 2: 创建 `code-run-common` 模块并迁移共享代码

**Files:**
- Create: `code-run-common/pom.xml`
- Create: `code-run-common/src/main/java/asia/hfh/code/common/base/BaseEntity.java`
- Create: `code-run-common/src/main/java/asia/hfh/code/common/bo/CreateTaskRequest.java`
- Create: `code-run-common/src/main/java/asia/hfh/code/common/core/LanguageConfig.java`
- Create: `code-run-common/src/main/java/asia/hfh/code/common/core/DockerCodeRunner.java`
- Create: `code-run-common/src/main/java/asia/hfh/code/common/core/DockerExecUtils.java`
- Create: `code-run-common/src/main/java/asia/hfh/code/common/entity/TaskEntity.java`
- Create: `code-run-common/src/main/java/asia/hfh/code/common/entity/UserEntity.java`
- Create: `code-run-common/src/main/java/asia/hfh/code/common/exception/ExceptionHandle.java`
- Create: `code-run-common/src/main/java/asia/hfh/code/common/handler/StringListTypeHandler.java`
- Create: `code-run-common/src/main/java/asia/hfh/code/common/mapper/TaskMapper.java`
- Create: `code-run-common/src/main/java/asia/hfh/code/common/mapper/UserMapper.java`
- Create: `code-run-common/src/main/java/asia/hfh/code/common/mq/TaskMessage.java`
- Create: `code-run-common/src/main/java/asia/hfh/code/common/service/CodeRunService.java`
- Create: `code-run-common/src/main/java/asia/hfh/code/common/service/TaskService.java`
- Create: `code-run-common/src/main/resources/mapper/TaskMapper.xml`

- [ ] **Step 1: 创建 `code-run-common/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>asia.hfh.code</groupId>
        <artifactId>code-run-platform</artifactId>
        <version>1.0.0</version>
    </parent>

    <artifactId>code-run-common</artifactId>
    <name>code-run-common</name>
    <description>Common entities, DTOs, utilities and core execution logic</description>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-jdbc</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-amqp</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>postgresql</artifactId>
            <version>42.7.7</version>
        </dependency>
        <dependency>
            <groupId>com.baomidou</groupId>
            <artifactId>mybatis-plus-spring-boot3-starter</artifactId>
        </dependency>
        <dependency>
            <groupId>cn.dev33</groupId>
            <artifactId>sa-token-spring-boot3-starter</artifactId>
        </dependency>
        <dependency>
            <groupId>com.github.docker-java</groupId>
            <artifactId>docker-java-core</artifactId>
        </dependency>
        <dependency>
            <groupId>com.github.docker-java</groupId>
            <artifactId>docker-java-transport-httpclient5</artifactId>
        </dependency>
        <dependency>
            <groupId>org.apache.httpcomponents.core5</groupId>
            <artifactId>httpcore5-h2</artifactId>
            <version>5.3.4</version>
        </dependency>
        <dependency>
            <groupId>org.apache.commons</groupId>
            <artifactId>commons-compress</artifactId>
            <version>1.24.0</version>
        </dependency>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>
        <dependency>
            <groupId>cn.dev33</groupId>
            <artifactId>sa-token-util</artifactId>
            <version>${sa-token.version}</version>
        </dependency>
    </dependencies>
</project>
```

- [ ] **Step 2: 迁移实体与 BO 类到 `code-run-common`**

将以下文件从原单模块路径复制到新路径，并修改 package 声明为 `asia.hfh.code.common.*`：
- `src/main/java/asia/hfh/code/base/BaseEntity.java` → `code-run-common/.../base/BaseEntity.java`
- `src/main/java/asia/hfh/code/bo/CreateTaskRequest.java` → `code-run-common/.../bo/CreateTaskRequest.java`
- `src/main/java/asia/hfh/code/core/LanguageConfig.java` → `code-run-common/.../core/LanguageConfig.java`
- `src/main/java/asia/hfh/code/core/DockerCodeRunner.java` → `code-run-common/.../core/DockerCodeRunner.java`
- `src/main/java/asia/hfh/code/core/DockerExecUtils.java` → `code-run-common/.../core/DockerExecUtils.java`
- `src/main/java/asia/hfh/code/entity/TaskEntity.java` → `code-run-common/.../entity/TaskEntity.java`
- `src/main/java/asia/hfh/code/handler/StringListTypeHandler.java` → `code-run-common/.../handler/StringListTypeHandler.java`
- `src/main/java/asia/hfh/code/mapper/TaskMapper.java` → `code-run-common/.../mapper/TaskMapper.java`
- `src/main/java/asia/hfh/code/mq/TaskMessage.java` → `code-run-common/.../mq/TaskMessage.java`
- `src/main/java/asia/hfh/code/exception/ExceptionHandle.java` → `code-run-common/.../exception/ExceptionHandle.java`

- [ ] **Step 3: 创建 `UserEntity.java`**

```java
package asia.hfh.code.common.entity;

import asia.hfh.code.common.base.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class UserEntity extends BaseEntity {

    private Long id;
    private String username;
    private String passwordHash;
    private String nickname;
    private String avatarUrl;
    private String oauthProvider;
    private String oauthOpenId;
}
```

- [ ] **Step 4: 创建 `UserMapper.java`**

```java
package asia.hfh.code.common.mapper;

import asia.hfh.code.common.entity.UserEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

public interface UserMapper extends BaseMapper<UserEntity> {
}
```

- [ ] **Step 5: 将服务接口迁移到 `code-run-common`**

```java
package asia.hfh.code.common.service;

import asia.hfh.code.common.bo.CreateTaskRequest;

import java.util.Map;

public interface CodeRunService {
    Map<String, Object> createAndExecuteTask(CreateTaskRequest req);
    Map<String, Object> getTaskResult(String exeName);
}
```

```java
package asia.hfh.code.common.service;

import asia.hfh.code.common.entity.TaskEntity;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

public interface TaskService extends IService<TaskEntity> {
    TaskEntity createTask(TaskEntity task);
    TaskEntity updateTask(Long id, TaskEntity task);
    boolean deleteTask(Long id);
    TaskEntity getTaskDetail(Long id);
    Page<TaskEntity> getTaskPage(Integer pageNum, Integer pageSize);
    Page<TaskEntity> getTaskPageByUserId(Long userId, Integer pageNum, Integer pageSize);
}
```

- [ ] **Step 6: 迁移 `TaskMapper.xml` 到 `code-run-common`**

将 `src/main/resources/mapper/TaskMapper.xml` 复制到 `code-run-common/src/main/resources/mapper/TaskMapper.xml`，保持 SQL 不变。

- [ ] **Step 7: 编译 `code-run-common` 验证无错**

Run: `mvn -pl code-run-common compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 8: Commit**

```bash
git add code-run-common/
git commit -m "feat(common): 创建公共模块并迁移共享实体、Mapper、MQ DTO 与核心执行逻辑"
```

---

## Task 3: 创建 `code-run-api` 模块

**Files:**
- Create: `code-run-api/pom.xml`

- [ ] **Step 1: 创建 `code-run-api/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>asia.hfh.code</groupId>
        <artifactId>code-run-platform</artifactId>
        <version>1.0.0</version>
    </parent>

    <artifactId>code-run-api</artifactId>
    <name>code-run-api</name>
    <description>External API contracts and Feign interfaces</description>

    <dependencies>
        <dependency>
            <groupId>asia.hfh.code</groupId>
            <artifactId>code-run-common</artifactId>
        </dependency>
    </dependencies>
</project>
```

- [ ] **Step 2: Commit**

```bash
git add code-run-api/
git commit -m "build(api): 创建 API 接口模块"
```

---

## Task 4: 创建 `code-run-master` 模块并迁移 HTTP API

**Files:**
- Create: `code-run-master/pom.xml`
- Create: `code-run-master/src/main/java/asia/hfh/code/master/MasterApplication.java`
- Create: `code-run-master/src/main/java/asia/hfh/code/master/controller/CodeRunController.java`
- Create: `code-run-master/src/main/java/asia/hfh/code/master/controller/TaskController.java`
- Create: `code-run-master/src/main/java/asia/hfh/code/master/mq/TaskProducer.java`
- Create: `code-run-master/src/main/java/asia/hfh/code/master/service/impl/CodeRunServiceImpl.java`
- Create: `code-run-master/src/main/java/asia/hfh/code/master/service/impl/TaskServiceImpl.java`
- Create: `code-run-master/src/main/resources/application.yml`
- Create: `code-run-master/src/main/resources/application-master.yml`
- Modify: `code-run-master/src/main/resources/application-dev.yml`
- Modify: `code-run-master/src/main/resources/application-prod.yml`

- [ ] **Step 1: 创建 `code-run-master/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>asia.hfh.code</groupId>
        <artifactId>code-run-platform</artifactId>
        <version>1.0.0</version>
    </parent>

    <artifactId>code-run-master</artifactId>
    <name>code-run-master</name>
    <description>HTTP API entry point and task dispatcher</description>

    <dependencies>
        <dependency>
            <groupId>asia.hfh.code</groupId>
            <artifactId>code-run-common</artifactId>
        </dependency>
        <dependency>
            <groupId>asia.hfh.code</groupId>
            <artifactId>code-run-api</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-amqp</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-redis</artifactId>
        </dependency>
        <dependency>
            <groupId>cn.dev33</groupId>
            <artifactId>sa-token-spring-boot3-starter</artifactId>
        </dependency>
        <dependency>
            <groupId>cn.dev33</groupId>
            <artifactId>sa-token-redis-jackson</artifactId>
        </dependency>
        <dependency>
            <groupId>org.apache.commons</groupId>
            <artifactId>commons-pool2</artifactId>
        </dependency>
        <dependency>
            <groupId>com.github.xiaoymin</groupId>
            <artifactId>knife4j-openapi3-jakarta-spring-boot-starter</artifactId>
        </dependency>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 2: 创建 `MasterApplication.java`**

```java
package asia.hfh.code.master;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.core.env.ConfigurableEnvironment;

import static cn.dev33.satoken.SaManager.log;

@SpringBootApplication(scanBasePackages = {"asia.hfh.code.common", "asia.hfh.code.master"})
@MapperScan("asia.hfh.code.common.mapper")
public class MasterApplication {

    public static void main(String[] args) {
        ConfigurableEnvironment env = SpringApplication.run(MasterApplication.class, args).getEnvironment();
        String port = env.getProperty("server.port");
        log.info("""
                
                +--------------------------------------------------------------+
                 Application: '{}' [MASTER] is running Success!
                 Local URL:    http://localhost:{}
                 Document:     http://localhost:{}/doc.html
                 Mode:         Master - Task Dispatch Server
                +--------------------------------------------------------------+
                """, env.getProperty("spring.application.name"), port, port);
    }
}
```

- [ ] **Step 3: 迁移并调整 Controller、Service、MQ Producer**

将原 `CodeRunController.java`、`TaskController.java`、`CodeRunServiceImpl.java`、`TaskServiceImpl.java`、`TaskProducer.java` 复制到 `code-run-master` 对应路径，修改 package 为 `asia.hfh.code.master.*`。

所有 import 从 `asia.hfh.code.*` 改为 `asia.hfh.code.common.*`。

例如 `CodeRunController.java`：

```java
package asia.hfh.code.master.controller;

import asia.hfh.code.common.bo.CreateTaskRequest;
import asia.hfh.code.common.service.CodeRunService;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@AllArgsConstructor
@RestController
@RequestMapping("/api")
public class CodeRunController {

    private final CodeRunService codeRunService;

    @PostMapping("/task/create")
    public Map<String, Object> createTask(@RequestBody CreateTaskRequest req) {
        return codeRunService.createAndExecuteTask(req);
    }

    @GetMapping("/task/result/{exeName}")
    public Map<String, Object> getTaskResult(@PathVariable String exeName) {
        return codeRunService.getTaskResult(exeName);
    }
}
```

- [ ] **Step 4: 迁移配置文件到 `code-run-master/src/main/resources/`**

将原 `src/main/resources/application.yml` 和 `application-master.yml` 复制到 `code-run-master`。
将 `application-dev.yml` / `application-prod.yml` 中与 Master 相关的配置（RabbitMQ、DB、Redis）提取到 `code-run-master` 的对应文件。

`code-run-master/src/main/resources/application.yml` 内容：

```yaml
spring:
  application:
    name: code-run-master
  profiles:
    active: dev

  rabbitmq:
    listener:
      simple:
        concurrency: 2
        max-concurrency: 10
        prefetch: 1
        acknowledge-mode: auto
        retry:
          enabled: true
          max-attempts: 3
          initial-interval: 1000

  jackson:
    time-zone: GMT+8
    date-format: yyyy-MM-dd HH:mm:ss
    serialization:
      write-date-keys-as-timestamps: false

  servlet:
    multipart:
      max-request-size: 10MB
      max-file-size: 10MB
      file-size-threshold: 2KB
      location: /tmp
      resolve-lazily: false

  cache:
    type: caffeine
    caffeine:
      spec: maximumSize=10000,expireAfterWrite=600s

  task:
    execution:
      pool:
        core-size: 8
        max-size: 16
        queue-capacity: 100
        keep-alive: 60s
      thread-name-prefix: async-task-
    scheduling:
      pool:
        size: 4
      thread-name-prefix: scheduling-

sa-token:
  token-name: sa-token
  timeout: 2592000
  is-share: true
  is-read-header: true
  is-read-cookie: true
  is-log: true
  token-style: uuid
  active-timeout: -1
  is-concurrent: true

mybatis-plus:
  mapper-locations: classpath:mapper/*.xml
  type-aliases-package: asia.hfh.code.common.entity
  type-handlers-package: asia.hfh.code.common.handler
  configuration:
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
  global-config:
    db-config:
      table-prefix:
      id-type: auto
      insert-strategy: not_null
      update-strategy: not_null

springdoc:
  swagger-ui:
    path: /swagger-ui.html
    tags-sorter: alpha
    operations-sorter: order
  api-docs:
    path: /v3/api-docs
  group-configs:
    - group: '用户端'
      paths-to-match: '/**'
      packages-to-scan: asia.hfh.code.master.controller

knife4j:
  enable: true
  setting:
    language: zh_cn
    enable-footer-custom: true
    footer-custom-content: "Apache License 2.0 | Copyright xiao he like sleep"
  basic:
    enable: true
    username: 1
    password: 1

logging:
  file:
    name: app.log
  logback:
    rollingpolicy:
      max-file-size: 100MB
      max-history: 30
      total-size-cap: 3GB
```

`code-run-master/src/main/resources/application-master.yml`：

```yaml
server:
  port: 8080
```

`code-run-master/src/main/resources/application-dev.yml`：

```yaml
spring:
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:code_run}
    username: ${DB_USERNAME:root}
    password: ${DB_PASSWORD:root}
    driver-class-name: org.postgresql.Driver
  redis:
    host: ${REDIS_HOST:localhost}
    port: ${REDIS_PORT:6379}
    password: ${REDIS_PASSWORD:}
    database: 0
    lettuce:
      pool:
        max-active: 8
        max-idle: 8
        min-idle: 0
  rabbitmq:
    host: ${RABBITMQ_HOST:localhost}
    port: ${RABBITMQ_PORT:5672}
    username: ${RABBITMQ_USER:root}
    password: ${RABBITMQ_PASSWORD:root}
    virtual-host: /
```

- [ ] **Step 5: 编译 Master 模块**

Run: `mvn -pl code-run-common,code-run-api,code-run-master compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 6: Commit**

```bash
git add code-run-master/
git commit -m "feat(master): 创建 Master 模块并迁移 HTTP API、任务分发与配置"
```

---

## Task 5: 创建 `code-run-worker` 模块并迁移 MQ 消费与 Docker 执行

**Files:**
- Create: `code-run-worker/pom.xml`
- Create: `code-run-worker/src/main/java/asia/hfh/code/worker/WorkerApplication.java`
- Create: `code-run-worker/src/main/java/asia/hfh/code/worker/config/DockerConfig.java`
- Create: `code-run-worker/src/main/java/asia/hfh/code/worker/mq/TaskConsumer.java`
- Create: `code-run-worker/src/main/resources/application.yml`
- Create: `code-run-worker/src/main/resources/application-worker.yml`
- Create: `code-run-worker/src/main/resources/application-dev.yml`
- Create: `code-run-worker/src/main/resources/application-prod.yml`

- [ ] **Step 1: 创建 `code-run-worker/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>asia.hfh.code</groupId>
        <artifactId>code-run-platform</artifactId>
        <version>1.0.0</version>
    </parent>

    <artifactId>code-run-worker</artifactId>
    <name>code-run-worker</name>
    <description>RabbitMQ consumer and Docker code execution worker</description>

    <dependencies>
        <dependency>
            <groupId>asia.hfh.code</groupId>
            <artifactId>code-run-common</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-amqp</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-redis</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 2: 创建 `WorkerApplication.java`**

```java
package asia.hfh.code.worker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.core.env.ConfigurableEnvironment;

import static cn.dev33.satoken.SaManager.log;

@SpringBootApplication(scanBasePackages = {"asia.hfh.code.common", "asia.hfh.code.worker"})
public class WorkerApplication {

    public static void main(String[] args) {
        ConfigurableEnvironment env = SpringApplication.run(WorkerApplication.class, args).getEnvironment();
        log.info("""
                
                +--------------------------------------------------------------+
                 Application: '{}' [WORKER] is running Success!
                 Mode:         Worker - Algorithm Execution Server
                 RabbitMQ:     {}
                +--------------------------------------------------------------+
                """, env.getProperty("spring.application.name"), env.getProperty("spring.rabbitmq.host", "localhost"));
    }
}
```

- [ ] **Step 3: 迁移 `DockerConfig.java` 和 `TaskConsumer.java`**

将原 `DockerConfig.java` 和 `TaskConsumer.java` 复制到 `code-run-worker`，package 改为 `asia.hfh.code.worker.*`，调整 import 到 `asia.hfh.code.common.*`。

- [ ] **Step 4: 创建 Worker 配置文件**

`code-run-worker/src/main/resources/application.yml`：

```yaml
spring:
  application:
    name: code-run-worker
  profiles:
    active: dev

  rabbitmq:
    listener:
      simple:
        concurrency: 2
        max-concurrency: 10
        prefetch: 1
        acknowledge-mode: auto
        retry:
          enabled: true
          max-attempts: 3
          initial-interval: 1000

  jackson:
    time-zone: GMT+8
    date-format: yyyy-MM-dd HH:mm:ss
    serialization:
      write-date-keys-as-timestamps: false

  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:code_run}
    username: ${DB_USERNAME:root}
    password: ${DB_PASSWORD:root}
    driver-class-name: org.postgresql.Driver

sa-token:
  token-name: sa-token
  timeout: 2592000
  is-share: true
  is-read-header: true
  is-read-cookie: true
  is-log: true
  token-style: uuid
  active-timeout: -1
  is-concurrent: true

mybatis-plus:
  mapper-locations: classpath:mapper/*.xml
  type-aliases-package: asia.hfh.code.common.entity
  type-handlers-package: asia.hfh.code.common.handler
  configuration:
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
  global-config:
    db-config:
      table-prefix:
      id-type: auto
      insert-strategy: not_null
      update-strategy: not_null

logging:
  file:
    name: worker.log
```

`code-run-worker/src/main/resources/application-worker.yml`：

```yaml
server:
  port: 8081
```

`code-run-worker/src/main/resources/application-dev.yml`：

```yaml
spring:
  rabbitmq:
    host: ${RABBITMQ_HOST:localhost}
    port: ${RABBITMQ_PORT:5672}
    username: ${RABBITMQ_USER:root}
    password: ${RABBITMQ_PASSWORD:root}
    virtual-host: /
```

- [ ] **Step 5: 编译 Worker 模块**

Run: `mvn -pl code-run-common,code-run-worker compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 6: Commit**

```bash
git add code-run-worker/
git commit -m "feat(worker): 创建 Worker 模块并迁移 MQ 消费与 Docker 执行配置"
```

---

## Task 6: 数据库变更 — 用户表与任务归属

**Files:**
- Modify: `sql/public.sql`
- Modify: `code-run-common/src/main/java/asia/hfh/code/common/entity/TaskEntity.java`

- [ ] **Step 1: 更新 `sql/public.sql`**

在文件末尾追加：

```sql
-- 系统用户表
CREATE TABLE IF NOT EXISTS "public"."sys_user"
(
    "id"              BIGSERIAL PRIMARY KEY,
    "username"        VARCHAR(64)  COLLATE "pg_catalog"."default" UNIQUE,
    "password_hash"   VARCHAR(128) COLLATE "pg_catalog"."default",
    "nickname"        VARCHAR(64)  COLLATE "pg_catalog"."default",
    "avatar_url"      VARCHAR(256) COLLATE "pg_catalog"."default",
    "oauth_provider"  VARCHAR(32)  COLLATE "pg_catalog"."default",
    "oauth_open_id"   VARCHAR(128) COLLATE "pg_catalog"."default",
    "created_at"      TIMESTAMPTZ DEFAULT now(),
    "updated_at"      TIMESTAMPTZ DEFAULT now()
);

COMMENT ON TABLE "public"."sys_user" IS '系统用户表';
COMMENT ON COLUMN "public"."sys_user"."id" IS '主键ID';
COMMENT ON COLUMN "public"."sys_user"."username" IS '用户名';
COMMENT ON COLUMN "public"."sys_user"."password_hash" IS '密码哈希';
COMMENT ON COLUMN "public"."sys_user"."nickname" IS '昵称';
COMMENT ON COLUMN "public"."sys_user"."avatar_url" IS '头像URL';
COMMENT ON COLUMN "public"."sys_user"."oauth_provider" IS 'OAuth提供商';
COMMENT ON COLUMN "public"."sys_user"."oauth_open_id" IS 'OAuth OpenID';
COMMENT ON COLUMN "public"."sys_user"."created_at" IS '创建时间';
COMMENT ON COLUMN "public"."sys_user"."updated_at" IS '更新时间';

-- 任务表增加用户ID
ALTER TABLE "public"."code_task"
    ADD COLUMN IF NOT EXISTS "user_id" BIGINT;

CREATE INDEX IF NOT EXISTS "idx_code_task_user_id" ON "public"."code_task" ("user_id");
```

- [ ] **Step 2: `TaskEntity` 增加 `userId` 字段**

```java
package asia.hfh.code.common.entity;

import asia.hfh.code.common.base.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("code_task")
public class TaskEntity extends BaseEntity {

    private Long id;
    private String exeName;
    private String language;
    private String code;

    @TableField(typeHandler = asia.hfh.code.common.handler.StringListTypeHandler.class)
    private List<String> args;

    private String status;
    private String result;
    private Long userId;
}
```

- [ ] **Step 3: Commit**

```bash
git add sql/public.sql code-run-common/src/main/java/asia/hfh/code/common/entity/TaskEntity.java
git commit -m "feat(db): 新增 sys_user 表并在 code_task 增加 user_id 字段"
```

---

## Task 7: 实现用户名/密码注册登录

**Files:**
- Create: `code-run-master/src/main/java/asia/hfh/code/master/controller/AuthController.java`
- Create: `code-run-master/src/main/java/asia/hfh/code/master/service/impl/AuthServiceImpl.java`
- Create: `code-run-master/src/main/java/asia/hfh/code/master/bo/RegisterRequest.java`
- Create: `code-run-master/src/main/java/asia/hfh/code/master/bo/LoginRequest.java`

- [ ] **Step 1: 创建请求 BO**

```java
package asia.hfh.code.master.bo;

import lombok.Data;

@Data
public class RegisterRequest {
    private String username;
    private String password;
}
```

```java
package asia.hfh.code.master.bo;

import lombok.Data;

@Data
public class LoginRequest {
    private String username;
    private String password;
}
```

- [ ] **Step 2: 创建 `AuthServiceImpl.java`**

```java
package asia.hfh.code.master.service.impl;

import asia.hfh.code.common.entity.UserEntity;
import asia.hfh.code.common.mapper.UserMapper;
import asia.hfh.code.master.bo.LoginRequest;
import asia.hfh.code.master.bo.RegisterRequest;
import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl {

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public SaResult register(RegisterRequest req) {
        if (req.getUsername() == null || req.getUsername().isBlank() || req.getPassword() == null || req.getPassword().length() < 6) {
            return SaResult.error("用户名或密码不符合要求");
        }

        UserEntity exist = userMapper.selectOne(new QueryWrapper<UserEntity>().eq("username", req.getUsername()));
        if (exist != null) {
            return SaResult.error("用户名已存在");
        }

        UserEntity user = new UserEntity();
        user.setUsername(req.getUsername());
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setNickname(req.getUsername());
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(user);

        return SaResult.ok("注册成功");
    }

    public SaResult login(LoginRequest req) {
        UserEntity user = userMapper.selectOne(new QueryWrapper<UserEntity>().eq("username", req.getUsername()));
        if (user == null || user.getPasswordHash() == null) {
            return SaResult.error("用户名或密码错误");
        }

        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            return SaResult.error("用户名或密码错误");
        }

        StpUtil.login(user.getId());
        return SaResult.data(Map.of(
                "token", StpUtil.getTokenValue(),
                "user", userInfo(user)
        ));
    }

    public SaResult logout() {
        StpUtil.logout();
        return SaResult.ok();
    }

    public SaResult userInfo() {
        long userId = StpUtil.getLoginIdAsLong();
        UserEntity user = userMapper.selectById(userId);
        if (user == null) {
            return SaResult.error("用户不存在");
        }
        return SaResult.data(userInfo(user));
    }

    private Map<String, Object> userInfo(UserEntity user) {
        return Map.of(
                "id", user.getId(),
                "username", user.getUsername(),
                "nickname", user.getNickname(),
                "avatarUrl", user.getAvatarUrl()
        );
    }
}
```

- [ ] **Step 3: 创建 `AuthController.java`**

```java
package asia.hfh.code.master.controller;

import asia.hfh.code.master.bo.LoginRequest;
import asia.hfh.code.master.bo.RegisterRequest;
import asia.hfh.code.master.service.impl.AuthServiceImpl;
import cn.dev33.satoken.util.SaResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthServiceImpl authService;

    @PostMapping("/register")
    public SaResult register(@RequestBody RegisterRequest req) {
        return authService.register(req);
    }

    @PostMapping("/login")
    public SaResult login(@RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @PostMapping("/logout")
    public SaResult logout() {
        return authService.logout();
    }

    @GetMapping("/user-info")
    public SaResult userInfo() {
        return authService.userInfo();
    }
}
```

- [ ] **Step 4: 在 `code-run-master/pom.xml` 增加 Spring Security Crypto**

```xml
<dependency>
    <groupId>org.springframework.security</groupId>
    <artifactId>spring-security-crypto</artifactId>
</dependency>
```

- [ ] **Step 5: 编译验证**

Run: `mvn -pl code-run-common,code-run-master compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 6: Commit**

```bash
git add code-run-master/
git commit -m "feat(auth): 实现用户名密码注册、登录、登出和用户信息查询"
```

---

## Task 8: 实现 GitHub OAuth 登录

**Files:**
- Create: `code-run-master/src/main/java/asia/hfh/code/master/config/OAuthProperties.java`
- Create: `code-run-master/src/main/java/asia/hfh/code/master/service/impl/OAuthServiceImpl.java`
- Create: `code-run-master/src/main/java/asia/hfh/code/master/controller/OAuthController.java`

- [ ] **Step 1: 定义 OAuth 配置属性**

```java
package asia.hfh.code.master.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "oauth")
public class OAuthProperties {

    private Provider github = new Provider();
    private Provider gitee = new Provider();

    @Data
    public static class Provider {
        private String clientId;
        private String clientSecret;
        private String redirectUri;
        private String authorizeUrl;
        private String tokenUrl;
        private String userInfoUrl;
        private String scope;
    }
}
```

- [ ] **Step 2: 创建 `OAuthServiceImpl.java`**

```java
package asia.hfh.code.master.service.impl;

import asia.hfh.code.common.entity.UserEntity;
import asia.hfh.code.common.mapper.UserMapper;
import asia.hfh.code.master.config.OAuthProperties;
import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class OAuthServiceImpl {

    private final OAuthProperties oauthProperties;
    private final UserMapper userMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestTemplate restTemplate = new RestTemplate();

    public String buildAuthorizeUrl(String provider) {
        OAuthProperties.Provider config = getProvider(provider);
        return config.getAuthorizeUrl()
                + "?client_id=" + config.getClientId()
                + "&redirect_uri=" + config.getRedirectUri()
                + "&scope=" + config.getScope()
                + "&response_type=code";
    }

    public SaResult callback(String provider, String code) {
        OAuthProperties.Provider config = getProvider(provider);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.setAccept(java.util.Collections.singletonList(MediaType.APPLICATION_JSON));

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("client_id", config.getClientId());
        params.add("client_secret", config.getClientSecret());
        params.add("code", code);
        params.add("redirect_uri", config.getRedirectUri());
        params.add("grant_type", "authorization_code");

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(params, headers);
        ResponseEntity<String> tokenResponse = restTemplate.postForEntity(config.getTokenUrl(), request, String.class);

        String accessToken = extractAccessToken(tokenResponse.getBody());
        if (accessToken == null) {
            return SaResult.error("获取 access_token 失败");
        }

        JsonNode userInfo = fetchUserInfo(config.getUserInfoUrl(), accessToken, provider);
        if (userInfo == null) {
            return SaResult.error("获取用户信息失败");
        }

        UserEntity user = findOrCreateUser(provider, userInfo);
        StpUtil.login(user.getId());

        return SaResult.data(Map.of(
                "token", StpUtil.getTokenValue(),
                "user", Map.of(
                        "id", user.getId(),
                        "username", user.getUsername(),
                        "nickname", user.getNickname(),
                        "avatarUrl", user.getAvatarUrl()
                )
        ));
    }

    private OAuthProperties.Provider getProvider(String provider) {
        return switch (provider.toLowerCase()) {
            case "github" -> oauthProperties.getGithub();
            case "gitee" -> oauthProperties.getGitee();
            default -> throw new IllegalArgumentException("不支持的 OAuth 提供商: " + provider);
        };
    }

    private String extractAccessToken(String responseBody) {
        try {
            JsonNode node = objectMapper.readTree(responseBody);
            if (node.has("access_token")) {
                return node.get("access_token").asText();
            }
        } catch (Exception e) {
            // GitHub 也可能返回 form-urlencoded
            for (String pair : responseBody.split("&")) {
                String[] kv = pair.split("=", 2);
                if (kv.length == 2 && kv[0].equals("access_token")) {
                    return kv[1];
                }
            }
        }
        return null;
    }

    private JsonNode fetchUserInfo(String url, String accessToken, String provider) {
        HttpHeaders headers = new HttpHeaders();
        if ("github".equalsIgnoreCase(provider)) {
            headers.setBearerAuth(accessToken);
            headers.set("Accept", "application/vnd.github+json");
            headers.set("X-GitHub-Api-Version", "2022-11-28");
        } else {
            headers.setBearerAuth(accessToken);
        }
        HttpEntity<Void> entity = new HttpEntity<>(headers);
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
        try {
            return objectMapper.readTree(response.getBody());
        } catch (Exception e) {
            return null;
        }
    }

    private UserEntity findOrCreateUser(String provider, JsonNode userInfo) {
        String openId = userInfo.has("id") ? userInfo.get("id").asText() : null;
        String login = userInfo.has("login") ? userInfo.get("login").asText() : (userInfo.has("name") ? userInfo.get("name").asText() : null);
        String avatar = userInfo.has("avatar_url") ? userInfo.get("avatar_url").asText() : null;

        UserEntity user = userMapper.selectOne(new QueryWrapper<UserEntity>()
                .eq("oauth_provider", provider)
                .eq("oauth_open_id", openId));

        if (user != null) {
            return user;
        }

        user = new UserEntity();
        user.setUsername(provider + "_" + openId);
        user.setNickname(login);
        user.setAvatarUrl(avatar);
        user.setOauthProvider(provider);
        user.setOauthOpenId(openId);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(user);
        return user;
    }
}
```

- [ ] **Step 3: 创建 `OAuthController.java`**

```java
package asia.hfh.code.master.controller;

import asia.hfh.code.master.service.impl.OAuthServiceImpl;
import cn.dev33.satoken.util.SaResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/oauth")
@RequiredArgsConstructor
public class OAuthController {

    private final OAuthServiceImpl oauthService;

    @GetMapping("/{provider}/authorize")
    public SaResult authorize(@PathVariable String provider) {
        return SaResult.data(oauthService.buildAuthorizeUrl(provider));
    }

    @PostMapping("/{provider}/callback")
    public SaResult callback(@PathVariable String provider, @RequestParam String code) {
        return oauthService.callback(provider, code);
    }
}
```

- [ ] **Step 4: 在 `application-dev.yml` 中增加 OAuth 配置示例**

```yaml
oauth:
  github:
    client-id: ${GITHUB_CLIENT_ID:}
    client-secret: ${GITHUB_CLIENT_SECRET:}
    redirect-uri: http://localhost:5173/oauth/callback
    authorize-url: https://github.com/login/oauth/authorize
    token-url: https://github.com/login/oauth/access_token
    user-info-url: https://api.github.com/user
    scope: read:user user:email
  gitee:
    client-id: ${GITEE_CLIENT_ID:}
    client-secret: ${GITEE_CLIENT_SECRET:}
    redirect-uri: http://localhost:5173/oauth/callback
    authorize-url: https://gitee.com/oauth/authorize
    token-url: https://gitee.com/oauth/token
    user-info-url: https://gitee.com/api/v5/user
    scope: user_info
```

- [ ] **Step 5: 在 `MasterApplication.java` 上启用配置属性绑定**

```java
@EnableConfigurationProperties(OAuthProperties.class)
```

并添加 import：`org.springframework.boot.context.properties.EnableConfigurationProperties`。

- [ ] **Step 6: 编译验证**

Run: `mvn -pl code-run-common,code-run-master compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 7: Commit**

```bash
git add code-run-master/
git commit -m "feat(oauth): 实现 GitHub 和 Gitee OAuth 登录回调"
```

---

## Task 9: 任务 API 关联当前用户

**Files:**
- Modify: `code-run-master/src/main/java/asia/hfh/code/master/controller/CodeRunController.java`
- Modify: `code-run-master/src/main/java/asia/hfh/code/master/controller/TaskController.java`
- Modify: `code-run-master/src/main/java/asia/hfh/code/master/service/impl/CodeRunServiceImpl.java`
- Modify: `code-run-master/src/main/java/asia/hfh/code/master/service/impl/TaskServiceImpl.java`
- Modify: `code-run-common/src/main/java/asia/hfh/code/common/service/TaskService.java`

- [ ] **Step 1: `CodeRunController` 增加 Sa-Token 登录校验**

```java
package asia.hfh.code.master.controller;

import asia.hfh.code.common.bo.CreateTaskRequest;
import asia.hfh.code.common.service.CodeRunService;
import cn.dev33.satoken.annotation.SaCheckLogin;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@AllArgsConstructor
@RestController
@RequestMapping("/api")
public class CodeRunController {

    private final CodeRunService codeRunService;

    @SaCheckLogin
    @PostMapping("/task/create")
    public Map<String, Object> createTask(@RequestBody CreateTaskRequest req) {
        return codeRunService.createAndExecuteTask(req);
    }

    @GetMapping("/task/result/{exeName}")
    public Map<String, Object> getTaskResult(@PathVariable String exeName) {
        return codeRunService.getTaskResult(exeName);
    }
}
```

- [ ] **Step 2: `CodeRunServiceImpl` 获取当前用户 ID 并写入任务**

```java
@Override
public Map<String, Object> createAndExecuteTask(CreateTaskRequest req) {
    String source = req.getCode();
    String language = req.getLanguage() != null ? req.getLanguage() : "c";

    LanguageConfig config = LanguageConfig.fromLanguage(language);
    if (config == null) {
        return SaResult.data(Map.of("success", false, "message", "不支持的语言: " + language));
    }

    String baseName = UUID.randomUUID().toString();
    long userId = StpUtil.getLoginIdAsLong();

    TaskEntity task = new TaskEntity();
    task.setExeName(baseName);
    task.setLanguage(language);
    task.setCode(source);
    task.setArgs(req.getArgs());
    task.setStatus("CREATED");
    task.setUserId(userId);
    task.setCreatedAt(new Date(System.currentTimeMillis()));
    task.setUpdatedAt(new Date(System.currentTimeMillis()));

    taskService.save(task);

    TaskMessage message = new TaskMessage();
    message.setExeName(baseName);
    message.setLanguage(language);
    message.setCode(source);
    message.setArgs(req.getArgs());

    taskProducer.sendTask(message);

    return SaResult.data(Map.of(
            "success", true,
            "exeName", baseName,
            "language", language,
            "message", "任务创建成功，已分发到Worker执行"
    ));
}
```

添加 import：`cn.dev33.satoken.stp.StpUtil`。

- [ ] **Step 3: `TaskController` 增加登录校验并只查询当前用户任务**

```java
package asia.hfh.code.master.controller;

import asia.hfh.code.common.entity.TaskEntity;
import asia.hfh.code.common.service.TaskService;
import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/task")
@RequiredArgsConstructor
@SaCheckLogin
public class TaskController {

    private final TaskService taskService;

    @PostMapping("/create")
    public SaResult createTask(@RequestBody TaskEntity task) {
        task.setUserId(StpUtil.getLoginIdAsLong());
        TaskEntity createdTask = taskService.createTask(task);
        return SaResult.data(createdTask);
    }

    @PutMapping("/update/{id}")
    public SaResult updateTask(@PathVariable Long id, @RequestBody TaskEntity task) {
        TaskEntity updatedTask = taskService.updateTask(id, task);
        return SaResult.data(updatedTask);
    }

    @DeleteMapping("/delete/{id}")
    public SaResult deleteTask(@PathVariable Long id) {
        boolean result = taskService.deleteTask(id);
        return result ? SaResult.ok() : SaResult.error("删除失败");
    }

    @GetMapping("/detail/{id}")
    public SaResult getTaskDetail(@PathVariable Long id) {
        TaskEntity task = taskService.getTaskDetail(id);
        return SaResult.data(task);
    }

    @GetMapping("/page")
    public SaResult getTaskPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<TaskEntity> result = taskService.getTaskPageByUserId(StpUtil.getLoginIdAsLong(), pageNum, pageSize);
        return SaResult.data(result);
    }
}
```

- [ ] **Step 4: `TaskService` 接口增加按用户分页**

已在 Task 2 中定义 `getTaskPageByUserId(Long userId, Integer pageNum, Integer pageSize)`。

- [ ] **Step 5: `TaskServiceImpl` 实现按用户分页**

```java
@Override
public Page<TaskEntity> getTaskPageByUserId(Long userId, Integer pageNum, Integer pageSize) {
    Page<TaskEntity> page = new Page<>(pageNum, pageSize);
    return this.lambdaQuery().eq(TaskEntity::getUserId, userId).orderByDesc(TaskEntity::getCreatedAt).page(page);
}
```

- [ ] **Step 6: 编译验证**

Run: `mvn -pl code-run-common,code-run-master compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 7: Commit**

```bash
git add code-run-master/ code-run-common/
git commit -m "feat(task): 任务创建和查询关联当前登录用户"
```

---

## Task 10: 清理原单模块源码与配置

**Files:**
- Delete: `src/main/java/asia/hfh/code/...`
- Delete: `src/main/resources/...`
- Delete: `src/test/java/asia/hfh/code/...`
- Delete: 根目录下原 `src` 文件夹

- [ ] **Step 1: 确认新模块已完整替代原模块功能后，删除原 `src` 目录**

Run:
```bash
rm -rf src
```

- [ ] **Step 2: 验证全项目编译通过**

Run: `mvn clean compile -DskipTests`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```bash
git add -A
git commit -m "chore: 移除原单模块源码，完成多模块迁移"
```

---

## Task 11: 更新 Docker Compose 与运行脚本

**Files:**
- Modify: `docker/docker-compose.yml`
- Modify: `CLAUDE.md`

- [ ] **Step 1: 在 `docker-compose.yml` 中拆分 Master 和 Worker 服务**

将原单一 app 服务替换为 master 和 worker 两个服务：

```yaml
services:
  # ... 现有 postgres, redis, rabbitmq 服务保持不变 ...

  code-run-master:
    build:
      context: ..
      dockerfile: docker/Dockerfile-app
    environment:
      - SPRING_PROFILES_ACTIVE=master,prod
      - DB_HOST=postgres
      - DB_PORT=5432
      - DB_NAME=code_run
      - DB_USERNAME=postgres
      - DB_PASSWORD=postgres
      - REDIS_HOST=redis
      - REDIS_PORT=6379
      - RABBITMQ_HOST=rabbitmq
      - RABBITMQ_PORT=5672
      - RABBITMQ_USER=admin
      - RABBITMQ_PASSWORD=admin
    ports:
      - "8080:8080"
    depends_on:
      - postgres
      - redis
      - rabbitmq

  code-run-worker:
    build:
      context: ..
      dockerfile: docker/Dockerfile-app
    environment:
      - SPRING_PROFILES_ACTIVE=worker,prod
      - DB_HOST=postgres
      - DB_PORT=5432
      - DB_NAME=code_run
      - DB_USERNAME=postgres
      - DB_PASSWORD=postgres
      - RABBITMQ_HOST=rabbitmq
      - RABBITMQ_PORT=5672
      - RABBITMQ_USER=admin
      - RABBITMQ_PASSWORD=admin
      - DOCKER_HOST=tcp://docker-daemon:2375
    depends_on:
      - postgres
      - rabbitmq
      - code-runner
    volumes:
      - workspace-data:/workspace
```

- [ ] **Step 2: 更新 `docker/Dockerfile-app` 以支持构建多模块项目**

```dockerfile
FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /app
COPY pom.xml .
COPY code-run-common/pom.xml code-run-common/
COPY code-run-api/pom.xml code-run-api/
COPY code-run-master/pom.xml code-run-master/
COPY code-run-worker/pom.xml code-run-worker/
RUN mvn dependency:go-offline -B

COPY code-run-common/src code-run-common/src
COPY code-run-api/src code-run-api/src
COPY code-run-master/src code-run-master/src
COPY code-run-worker/src code-run-worker/src
RUN mvn clean package -DskipTests -B

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
ARG MODULE=code-run-master
COPY --from=build /app/${MODULE}/target/${MODULE}-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

- [ ] **Step 3: 更新 `CLAUDE.md` 中的构建和运行命令**

将文档中所有 `mvn spring-boot:run` 命令更新为：

```bash
# Master
mvn spring-boot:run -pl code-run-master -Dspring-boot.run.profiles=master,dev

# Worker
mvn spring-boot:run -pl code-run-worker -Dspring-boot.run.profiles=worker,dev -Dspring-boot.run.arguments=--server.port=8081
```

- [ ] **Step 4: Commit**

```bash
git add docker/ CLAUDE.md
git commit -m "chore(docker): 更新 Docker Compose 与 Dockerfile 以支持多模块后端"
```

---

## Task 12: 后端构建与单元测试验证

**Files:**
- Modify: 必要时修复编译/测试错误

- [ ] **Step 1: 全量编译**

Run: `mvn clean compile -DskipTests`
Expected: `BUILD SUCCESS`

- [ ] **Step 2: 打包验证**

Run: `mvn clean package -DskipTests`
Expected: 生成 `code-run-master-1.0.0.jar` 和 `code-run-worker-1.0.0.jar`

- [ ] **Step 3: 运行现有测试**

Run: `mvn test`
Expected: 除需要 Docker 的测试外全部通过

- [ ] **Step 4: 运行 Worker 专属测试**

Run: `mvn test -pl code-run-worker -Dtest=DockerTlsTest -Dspring.profiles.active=worker`
Expected: 如果本地 Docker 可用则通过

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "test: 验证多模块后端构建与测试"
```

---

## Self-Review

### Spec coverage

| 设计文档要求 | 对应任务 |
|---|---|
| 按角色拆分模块 | Task 1-5 |
| 新增 `sys_user` 表、`code_task.user_id` | Task 6 |
| 用户名/密码注册登录 | Task 7 |
| GitHub/Gitee OAuth | Task 8 |
| 任务 API 关联用户 | Task 9 |
| Docker Compose 更新 | Task 11 |

### Placeholder scan

- 无 "TBD"/"TODO"
- 所有代码步骤均给出完整代码
- 所有命令均给出预期输出

### Type consistency

- `UserEntity` 与 `sys_user` 表字段一致
- `TaskEntity.userId` 与 `code_task.user_id` 一致
- OAuth 配置属性类在 `OAuthServiceImpl` 中使用方法一致

