FROM alpine:3.18

# 使用阿里云镜像源加速
RUN sed -i 's/dl-cdn.alpinelinux.org/mirrors.aliyun.com/g' /etc/apk/repositories

# 安装通用依赖（bash、curl、icu 等 .NET 运行所需）
RUN apk add --no-cache \
   bash curl ca-certificates libc-dev \
   gcc g++ musl-dev make \
   openjdk17 \
   python3 py3-pip \
   nodejs npm \
   rust cargo \
   go \
   icu-libs

# 使用微软官方脚本安装 .NET 8 SDK（Alpine 3.18 稳定支持）
ENV DOTNET_ROOT=/usr/share/dotnet
ENV PATH="${PATH}:${DOTNET_ROOT}:${DOTNET_ROOT}/tools"
RUN curl -fsSL https://dot.net/v1/dotnet-install.sh -o /tmp/dotnet-install.sh \
 && chmod +x /tmp/dotnet-install.sh \
 && /tmp/dotnet-install.sh --channel 8.0 --install-dir ${DOTNET_ROOT} \
 && rm /tmp/dotnet-install.sh \
 && dotnet --info

# 安装 dotnet-script 全局工具，并确保所有用户可执行
RUN dotnet tool install --global dotnet-script \
 && chmod -R +rx ${DOTNET_ROOT}/tools \
 && ls -la ${DOTNET_ROOT}/tools \
 && ln -sf ${DOTNET_ROOT}/tools/dotnet-script /usr/local/bin/dotnet-script \
 && chmod +x /usr/local/bin/dotnet-script \
 && /usr/local/bin/dotnet-script --version

# 确保 nobody 用户可执行
RUN mkdir -p /workspace && chmod 777 /workspace

WORKDIR /workspace

# 默认命令保持容器运行，方便 docker exec
CMD ["sh"]
