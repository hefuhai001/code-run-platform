# 用户认证与登录注册系统设计

## 目标
为 Code Run Platform 增加完整的用户认证体系：注册、登录、邮箱验证码、滑块验证码、角色区分，并将用户与任务记录关联。

## 设计决策

### 1. 用户角色
- `USER`：普通用户，只能运行代码和查看自己的任务记录。
- `ADMIN`：管理员，可以查看所有用户/任务/Worker 状态（本阶段仅建表与权限预留，后续扩展）。

### 2. 主键方案
- 所有业务表主键使用 `BIGINT`，由 MyBatis-Plus 雪花算法生成（`IdType.ASSIGN_ID`）。
- Jackson 配置 `Long` → `String` 序列化，避免前端 JS 精度丢失。

### 3. 数据库表

```sql
-- 用户表
CREATE TABLE IF NOT EXISTS `user` (
    `id`              BIGINT       PRIMARY KEY COMMENT '雪花ID',
    `username`        VARCHAR(32)  NOT NULL UNIQUE COMMENT '用户名',
    `email`           VARCHAR(64)  NOT NULL UNIQUE COMMENT '邮箱',
    `password`        VARCHAR(128) NOT NULL COMMENT 'Spring Security加密后的密码',
    `nickname`        VARCHAR(32)  NULL COMMENT '昵称',
    `avatar`          VARCHAR(255) NULL COMMENT '头像URL',
    `role`            VARCHAR(16)  NOT NULL DEFAULT 'USER' COMMENT '角色：ADMIN/USER',
    `status`          TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
    `email_verified`  TINYINT      NOT NULL DEFAULT 0 COMMENT '邮箱是否验证：1是 0否',
    `created_at`      DATETIME     DEFAULT CURRENT_TIMESTAMP,
    `updated_at`      DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- 任务记录增加 user_id 外键
ALTER TABLE `code_task` ADD COLUMN `user_id` BIGINT NULL COMMENT '用户ID';
```

### 4. 登录注册流程

#### 注册
1. 用户填写用户名、邮箱、密码。
2. 前端滑块验证（极验），通过后才能点击"发送验证码"。
3. 后端发送邮箱验证码，存入 Redis，5 分钟有效。
4. 用户填写验证码，提交注册。
5. 后端校验验证码、用户名/邮箱唯一性，加密密码后写入 `user` 表。
6. 自动登录，发放 Sa-Token。

#### 登录
1. 用户输入用户名或邮箱 + 密码。
2. 前端滑块验证（极验）。
3. 后端根据用户名或邮箱查找用户。
4. 使用 Spring Security 的 `PasswordEncoder` 校验密码。
5. 使用 Sa-Token 登录并返回 token。

### 5. 滑块验证码
- 接入第三方：极验（Geetest）v4。
- 前端在"发送验证码"和"登录/注册"提交前都必须完成滑块验证。
- 后端校验极验二次验证接口，确保验证结果有效。

### 6. 技术选型
- 认证框架：Sa-Token（已引入）
- 密码加密：Spring Security Crypto（`BCryptPasswordEncoder`）
- ORM：MyBatis-Plus（已引入）
- 缓存：Redis（已引入）
- 滑块验证码：极验 Geetest v4
- 邮箱：Spring Mail（已配置）
- 前端：Vue 3 + Ant Design Vue + Vue Router（新增依赖）

### 7. 页面规划
- `/login`：登录页
- `/register`：注册页
- `/`：现有代码运行主页（登录后可访问）
- 主题色：`#8e4320`

### 8. API 设计
- `POST /api/auth/captcha`：获取滑块验证配置（challenge 等）
- `POST /api/auth/email-code`：发送邮箱验证码（需滑块验证结果）
- `POST /api/auth/register`：注册
- `POST /api/auth/login`：登录
- `GET /api/auth/info`：获取当前登录用户信息
- `POST /api/auth/logout`：登出

### 9. 前端状态
- 使用 `pinia` 管理用户登录态。
- 路由守卫：未登录访问 `/` 重定向到 `/login`。
- Axios 拦截器自动携带 `satoken` Cookie。

## 待确认事项
- 是否还需要"忘记密码"功能？
- 极验 v4 的 `captchaId` 和 `captchaKey` 是否已有账号？
