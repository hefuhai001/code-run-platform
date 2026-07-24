# syntax=docker/dockerfile:1

# 阶段一：使用 node 基础镜像编译前端
FROM node:22 AS builder

WORKDIR /app

RUN corepack enable pnpm && \
    pnpm config set registry https://registry.npmmirror.com

COPY package.json pnpm-lock.yaml ./
RUN pnpm install --ignore-scripts && \
    pnpm store prune

COPY . .
RUN pnpm run build

# 阶段二：仅保留产物，导出体积极小
FROM scratch
COPY --from=builder /app/dist /dist