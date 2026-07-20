# ==================== 构建阶段 ====================
FROM node:22 AS builder

# 设置工作目录
WORKDIR /app

# 启用 pnpm 并设置镜像源
RUN corepack enable pnpm && \
    pnpm config set registry https://registry.npmmirror.com

# 复制 pnpm 相关文件
COPY package.json pnpm-lock.yaml ./

# 安装依赖（忽略生命周期脚本，构建需要 devDependencies）
RUN pnpm install --ignore-scripts && \
    pnpm store prune

# 复制源代码
COPY . .

# 构建生产版本
RUN pnpm run build

# ==================== 运行阶段 ====================
FROM nginx:1.30-alpine

# 安装必要工具
RUN apk add --no-cache curl tzdata && \
    rm -rf /var/cache/apk/*

# 设置时区
ENV TZ=Asia/Shanghai

# 从构建阶段复制构建产物
COPY --from=builder /app/dist /usr/share/nginx/html

# 复制 nginx 配置文件
COPY default.conf /etc/nginx/conf.d/default.conf

# 暴露端口
EXPOSE 80

# 健康检查
HEALTHCHECK --interval=30s --timeout=10s --start-period=10s --retries=3 \
    CMD curl -f http://localhost/ || exit 1

# 启动 nginx
CMD ["nginx", "-g", "daemon off;"]