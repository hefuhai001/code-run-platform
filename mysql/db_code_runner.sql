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

-- 题目表
CREATE TABLE IF NOT EXISTS `question`
(
    `id`                   BIGINT PRIMARY KEY COMMENT '雪花ID',
    `title`                VARCHAR(128) NOT NULL COMMENT '题目标题',
    `difficulty`           TINYINT      NOT NULL DEFAULT 1 COMMENT '难度：1简单 2中等 3困难',
    `content`              TEXT         NOT NULL COMMENT '题目描述（Markdown）',
    `function_signature`   JSON         NULL COMMENT '各语言函数签名 {"language": "signature"}',
    `supported_languages`  JSON         NULL COMMENT '支持的编程语言列表',
    `time_limit`           INT          NOT NULL DEFAULT 1000 COMMENT '单用例时间限制 ms',
    `memory_limit`         INT          NOT NULL DEFAULT 256 COMMENT '内存限制 MB',
    `status`               TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1上线 0下线',
    `created_at`             DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`             DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='题目表';

-- 测试用例表
CREATE TABLE IF NOT EXISTS `question_test_case`
(
    `id`               BIGINT AUTO_INCREMENT PRIMARY KEY,
    `question_id`      BIGINT NOT NULL COMMENT '题目ID',
    `input`            TEXT   NULL COMMENT '输入数据',
    `expected_output`  TEXT   NULL COMMENT '期望输出',
    `is_sample`        TINYINT NOT NULL DEFAULT 0 COMMENT '是否为示例用例：1是 0否',
    `sort_order`       INT    NOT NULL DEFAULT 0 COMMENT '排序',
    INDEX `idx_question_id` (`question_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='题目测试用例表';

-- 提交记录表
CREATE TABLE IF NOT EXISTS `question_submission`
(
    `id`             BIGINT PRIMARY KEY COMMENT '雪花ID',
    `user_id`        BIGINT       NOT NULL COMMENT '提交用户ID',
    `question_id`    BIGINT       NOT NULL COMMENT '题目ID',
    `language`       VARCHAR(32)  NOT NULL COMMENT '提交语言',
    `code`           TEXT         NOT NULL COMMENT '提交代码',
    `status`         VARCHAR(32)  NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/JUDGING/ACCEPTED/WRONG_ANSWER/RUNTIME_ERROR/TIME_LIMIT_EXCEEDED/MEMORY_LIMIT_EXCEEDED/COMPILE_ERROR/SYSTEM_ERROR',
    `passed_count`   INT          NOT NULL DEFAULT 0 COMMENT '通过用例数',
    `total_count`    INT          NOT NULL DEFAULT 0 COMMENT '总用例数',
    `result`         JSON         NULL COMMENT '判题结果JSON',
    `created_at`     DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`     DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX `idx_user_question` (`user_id`, `question_id`),
    INDEX `idx_question_id` (`question_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='题目提交记录表';

-- 示例题目：A + B 问题
INSERT INTO `question` (`id`, `title`, `difficulty`, `content`, `function_signature`, `supported_languages`, `time_limit`, `memory_limit`, `status`)
VALUES (1, 'A + B 问题', 1,
        '## 题目描述\n\n输入两个整数 A 和 B，输出它们的和。\n\n## 输入格式\n\n一行两个整数 A 和 B。\n\n## 输出格式\n\n一个整数，表示 A + B。\n\n## 数据范围\n\n-10^9 ≤ A, B ≤ 10^9',
        '{"c": "int main() {\\n    int a, b;\\n    scanf(\\"%d %d\\", &a, &b);\\n    printf(\\"%d\\\\n\\", a + b);\\n    return 0;\\n}", "cpp": "int main() {\\n    int a, b;\\n    std::cin >> a >> b;\\n    std::cout << a + b << std::endl;\\n    return 0;\\n}", "java": "public class Main {\\n    public static void main(String[] args) {\\n        // 读取输入并输出结果\\n    }\\n}", "python": "def solve():\\n    # 读取输入并输出结果\\n    pass\\n\\nsolve()", "javascript": "function solve() {\\n    // 读取输入并输出结果\\n}\\n\\nsolve();", "go": "package main\\n\\nimport \\"fmt\\"\\n\\nfunc main() {\\n    var a, b int\\n    fmt.Scan(&a, &b)\\n    fmt.Println(a + b)\\n}", "rust": "fn main() {\\n    // 读取输入并输出结果\\n}"}',
        '["c", "cpp", "java", "python", "javascript", "go", "rust"]',
        1000, 256, 1);

INSERT INTO `question_test_case` (`question_id`, `input`, `expected_output`, `is_sample`, `sort_order`)
VALUES (1, '1 2\\n', '3\\n', 1, 1),
       (1, '5 7\\n', '12\\n', 0, 2),
       (1, '-1 1\\n', '0\\n', 0, 3);

-- 示例题目：两数之和（输出下标）
INSERT INTO `question` (`id`, `title`, `difficulty`, `content`, `function_signature`, `supported_languages`, `time_limit`, `memory_limit`, `status`)
VALUES (2, '两数之和', 1,
        '## 题目描述\n\n给定一个整数数组 nums 和一个整数目标值 target，请你在该数组中找出和为目标值 target 的两个整数，并输出它们的下标（从 0 开始）。\n\n## 输入格式\n\n第一行：n target\n第二行：n 个整数\n\n## 输出格式\n\n两个整数，表示下标。\n\n## 数据范围\n\n2 ≤ nums.length ≤ 10^4，-10^9 ≤ nums[i] ≤ 10^9',
        '{"c": "\\/\\/ twoSum 函数签名\\nvoid twoSum(int* nums, int numsSize, int target, int* returnSize);", "cpp": "\\/\\/ twoSum 函数签名\\nstd::vector<int> twoSum(std::vector<int>& nums, int target);", "java": "public class Main {\\n    public static int[] twoSum(int[] nums, int target) {\\n        \\/\\/ 实现逻辑\\n    }\\n}", "python": "def two_sum(nums: list[int], target: int) -> list[int]:\\n    # 实现逻辑\\n    pass", "javascript": "function twoSum(nums, target) {\\n    \\/\\/ 实现逻辑\\n}", "go": "package main\\n\\nfunc twoSum(nums []int, target int) []int {\\n    \\/\\/ 实现逻辑\\n}", "rust": "fn two_sum(nums: Vec<i32>, target: i32) -> Vec<usize> {\\n    \\/\\/ 实现逻辑\\n}"}',
        '["c", "cpp", "java", "python", "javascript", "go", "rust"]',
        1000, 256, 1);

INSERT INTO `question_test_case` (`question_id`, `input`, `expected_output`, `is_sample`, `sort_order`)
VALUES (2, '4 9\\n2 7 11 15\\n', '0 1\\n', 1, 1),
       (2, '3 6\\n3 2 4\\n', '1 2\\n', 0, 2),
       (2, '2 6\\n3 3\\n', '0 1\\n', 0, 3);

-- 初始管理员账号（密码：123456，bcrypt加密）
-- 如果不需要默认管理员，可以注释掉
INSERT INTO `user` (`id`, `username`, `email`, `password`, `nickname`, `role`, `status`, `email_verified`)
VALUES (1, 'admin', 'admin@example.com', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5E', '管理员', 'admin', 1, 1);

