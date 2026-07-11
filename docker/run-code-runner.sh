#!/bin/sh

# 构建镜像并打标签 code-runner:slim
# 使用 docker/ 目录作为构建上下文，Dockerfile 位于该目录下
docker build -t code-runner:slim -f docker/Dockerfile docker

# 运行容器，永不退出
# -d 后台运行
# --name 容器名
# -v 挂载 workspace-data 卷
# 通过 trap + sleep 捕获 SIGTERM 并无限循环保持存活
docker run -d \
  --name code-runner \
  -v workspace-data:/workspace \
  code-runner:slim \
  sh -c "trap 'exit 0' SIGTERM SIGINT; while :; do sleep 86400 & wait; done"
