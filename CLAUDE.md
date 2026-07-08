# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

A Spring Boot distributed online code execution engine. A single Maven project is deployed in two roles:

- **Master** (`master` profile): HTTP API entry point. Receives code, persists a task row in PostgreSQL, and pushes a message to RabbitMQ.
- **Worker** (`worker` profile): Consumes messages from RabbitMQ, compiles and runs the code inside a Docker container via Docker Java, then writes the result back to PostgreSQL.

Both roles share the same JAR and the same database. Role-specific beans are gated with `@Profile("master")` or `@Profile("worker")`. The local development workflow runs one Master process and one Worker process side by side.

## Common commands

Build the project:

```bash
mvn clean package -DskipTests
```

Run all tests:

```bash
mvn test
```

Run a single test class:

```bash
mvn test -Dtest=CodeApplicationTests
```

`DockerTlsTest` autowires the `DockerClient` bean, which is only created in the `worker` profile, so run it as:

```bash
mvn test -Dtest=DockerTlsTest -Dspring.profiles.active=worker
```

Local development (requires PostgreSQL, Redis, RabbitMQ, and the `code-runner` Docker container to be running):

```bash
# Terminal 1 — Master on port 8080
mvn spring-boot:run -D"spring-boot.run.profiles"=master,dev

# Terminal 2 — Worker on port 8081
mvn spring-boot:run -D"spring-boot.run.profiles"=worker,dev -D"spring-boot.run.arguments"=--server.port=8081
```

Docker Compose full stack:

```bash
cd docker
docker compose up -d --build
```

## High-level architecture

### Profile-based role split

- `application.yml` — shared configuration (RabbitMQ listener behavior, Jackson, Sa-Token, MyBatis-Plus, Knife4j).
- `application-master.yml` — sets `server.port=8080`.
- `application-worker.yml` — sets `server.port=8081`.
- `application-dev.yml` / `application-prod.yml` — supply connection strings for PostgreSQL, Redis, RabbitMQ, and Docker. Multiple profiles are combined (`master,dev`, `worker,dev`, `master,prod`, `worker,prod`); later files override earlier ones.

`@Profile("master")` is used on HTTP controllers (`CodeRunController`, `TaskController`), `TaskProducer`, and `CodeRunServiceImpl`. `@Profile("worker")` is used on `TaskConsumer`, `DockerCodeRunner`, and `DockerConfig`.

### Code execution flow

1. `CodeRunController.createTask` receives `CreateTaskRequest` (`language`, `code`, `args`).
2. `CodeRunServiceImpl` validates the language against `LanguageConfig`, generates a UUID as `exeName`, inserts a `code_task` row with `status=CREATED`, and sends a `TaskMessage` to RabbitMQ queue `code.task.queue`.
3. `TaskConsumer` on a Worker picks up the message, updates the row to `RUNNING`, and calls `DockerCodeRunner.run`.
4. `DockerCodeRunner` maps the language to a `LanguageConfig`, copies the source into the `code-runner` container as a tar archive, and executes a shell command built from the language's compile and run templates.
5. The Worker updates the row with `status=COMPLETED` or `ERROR` and the captured output.
6. The caller polls `GET /api/task/result/{exeName}`.

### Language support

Languages are defined entirely in `LanguageConfig.java`. Each entry specifies the file extension, whether the language needs a per-task subdirectory (`useSubDir`, used by Java so the public class can be named `Main`), compile and run command templates, and error keywords scanned from output. Adding a language normally only requires adding a new enum constant; no controller or service code changes are needed.

### Docker execution details

- `DockerConfig` creates the `DockerClient` from `docker.host`, `docker.tls-verify`, and optional TLS certificates in `classpath:docker-certs`.
- `DockerExecUtils` handles tar packaging, copying archives into the container, and running `sh -c` commands while collecting stdout/stderr.
- The `code-runner` container (built from `docker/Dockerfile`) is expected to be running and reachable from the Worker. It contains the compilers/runtimes and a `/workspace` directory.
- In `docker-compose.yml`, the Worker and `code-runner` share a `workspace-data` volume so the Docker Java copy/exec cycle operates on the same filesystem.

### Database

- PostgreSQL table `code_task` stores tasks. The `args` column is a PostgreSQL `text[]` mapped to `List<String>` by `StringListTypeHandler`.
- MyBatis-Plus is used for CRUD and pagination. Custom SQL for task detail and pagination is in `src/main/resources/mapper/TaskMapper.xml`.

## Important file locations

- Main class: `src/main/java/asia/hfh/code/ApiApplication.java`
- Language definitions: `src/main/java/asia/hfh/code/core/LanguageConfig.java`
- Docker execution: `src/main/java/asia/hfh/code/core/DockerCodeRunner.java`, `DockerExecUtils.java`
- MQ config: `src/main/java/asia/hfh/code/mq/RabbitMQConfig.java`
- Profile configs: `src/main/resources/application*.yml`
- SQL schema: `sql/public.sql`
- Docker stack: `docker/docker-compose.yml`, `docker/Dockerfile`, `docker/Dockerfile-app`
- API docs (when Master is running): `http://localhost:8080/doc.html`

## Notes for changes

- When modifying a language's compile/run behavior, edit `LanguageConfig` and verify the templates work inside the `code-runner` container defined by `docker/Dockerfile`.
- Worker-side code relies on the `code-runner` container being available and named consistently with `docker.container-name`. Local dev and Docker Compose use different connection paths for the Docker daemon; review `application-dev.yml` and `application-prod.yml` before changing defaults.
- Because the Master and Worker share the database but use different profiles, be careful when moving beans between profiles: anything that writes tasks or consumes messages must remain available to the correct role.