
**终端 1 — 启动 Master（端口 8080）：**

```bash
./mvnw spring-boot:run -D"spring-boot.run.profiles"=master,dev
```

**终端 2 — 启动 Worker（端口 8081）：**

```bash
./mvnw spring-boot:run -D"spring-boot.run.profiles"=worker,dev -D"spring-boot.run.arguments"=--server.port=8081
```
