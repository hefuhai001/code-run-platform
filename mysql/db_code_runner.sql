-- 用户表
CREATE TABLE IF NOT EXISTS `user`
(
    `id`             BIGINT       PRIMARY KEY COMMENT '雪花ID',
    `username`       VARCHAR(32)  NOT NULL UNIQUE COMMENT '用户名',
    `email`          VARCHAR(64)  NOT NULL UNIQUE COMMENT '邮箱',
    `password`       VARCHAR(128) NOT NULL COMMENT 'Spring Security加密后的密码',
    `nickname`       VARCHAR(32)  NULL COMMENT '昵称',
    `avatar`         VARCHAR(255) NULL COMMENT '头像URL',
    `role`           VARCHAR(16)  NOT NULL DEFAULT 'USER' COMMENT '角色：ADMIN/USER',
    `status`         TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
    `email_verified` TINYINT      NOT NULL DEFAULT 0 COMMENT '邮箱是否验证：1是 0否',
    `created_at`     DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`     DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- 代码执行任务表
CREATE TABLE IF NOT EXISTS `code_task`
(
    `id`          BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id`     BIGINT       NULL COMMENT '用户ID（雪花ID）',
    `exe_name`    VARCHAR(100) NOT NULL COMMENT '可执行文件名（UUID，不含扩展名）',
    `language`    VARCHAR(32)  NOT NULL DEFAULT 'c' COMMENT '编程语言标识：c/cpp/java/python/javascript/rust/dotnet/go',
    `code`        TEXT         NOT NULL COMMENT '源代码内容',
    `args`        JSON         NULL COMMENT '命令行参数列表',
    `status`      VARCHAR(20)  NOT NULL DEFAULT 'CREATED' COMMENT '任务状态：CREATED/RUNNING/COMPLETED/FAILED',
    `result`      TEXT         NULL COMMENT '执行输出结果',
    `created_at`  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='代码执行任务表';
