# 在线算法刷题模块设计文档

## 目标

实现类 LeetCode 的在线运行算法刷题功能：
- 用户查看题目列表
- 点击题目查看详情并开始做题
- 提交代码后使用预设测试用例进行判题

## 范围

本期实现核心闭环：题目展示、示例运行、提交判题、提交记录。后台管理题目录入通过手写 SQL 初始化，不做 CMS 后台。

## 数据库设计

### 1. question（题目表）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 雪花ID |
| title | VARCHAR(128) | 题目标题 |
| difficulty | TINYINT | 1简单 2中等 3困难 |
| content | TEXT | 题目描述（Markdown） |
| function_signature | VARCHAR(255) | 函数签名示例 |
| supported_languages | JSON | 支持的编程语言列表 |
| time_limit | INT | 单用例时间限制 ms，默认 1000 |
| memory_limit | INT | 内存限制 MB，默认 256 |
| status | TINYINT | 0下线 1上线，默认 1 |
| created_at | DATETIME | 创建时间 |
| updated_at | DATETIME | 更新时间 |

### 2. question_test_case（测试用例表）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 自增ID |
| question_id | BIGINT | 题目ID |
| input | TEXT | 输入数据 |
| expected_output | TEXT | 期望输出 |
| is_sample | TINYINT | 1为示例用例 0为隐藏用例 |
| sort_order | INT | 排序 |

### 3. question_submission（提交记录表）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 雪花ID |
| user_id | BIGINT | 提交用户ID |
| question_id | BIGINT | 题目ID |
| language | VARCHAR(32) | 提交语言 |
| code | TEXT | 提交代码 |
| status | VARCHAR(32) | 提交状态 |
| passed_count | INT | 通过用例数 |
| total_count | INT | 总用例数 |
| result | JSON | 详细判题结果 |
| created_at | DATETIME | 创建时间 |
| updated_at | DATETIME | 更新时间 |

#### 提交状态枚举

- PENDING：等待判题
- JUDGING：判题中
- ACCEPTED：全部通过
- WRONG_ANSWER：答案错误
- RUNTIME_ERROR：运行错误
- TIME_LIMIT_EXCEEDED：超时
- MEMORY_LIMIT_EXCEEDED：超内存
- COMPILE_ERROR：编译错误
- SYSTEM_ERROR：系统错误

## 后端接口设计

### 公开接口

- `GET /api/question/page?pageNum=1&pageSize=10&keyword=&difficulty=` 分页查询上线题目列表
- `GET /api/question/{id}` 获取题目详情，包含示例测试用例

### 需登录接口

- `POST /api/question/{id}/run` 运行示例用例（不记录提交）
- `POST /api/question/{id}/submit` 提交代码（执行全部用例并记录）
- `GET /api/question/submission/{id}` 获取提交结果
- `GET /api/question/{id}/submissions` 当前用户该题目提交历史

## 代码结构

后端新增 `com.hfh.api.modules.question` 包：

```
question
├── controller
│   └── QuestionController.java
├── dto
│   ├── RunCodeRequest.java
│   ├── SubmitCodeRequest.java
│   └── QuestionPageQuery.java
├── entity
│   ├── Question.java
│   ├── QuestionTestCase.java
│   └── QuestionSubmission.java
├── mapper
│   ├── QuestionMapper.java
│   ├── QuestionTestCaseMapper.java
│   └── QuestionSubmissionMapper.java
├── service
│   ├── impl
│   │   ├── QuestionServiceImpl.java
│   │   └── QuestionSubmissionServiceImpl.java
│   ├── QuestionService.java
│   └── QuestionSubmissionService.java
└── bo
    ├── JudgeResult.java
    └── TestCaseResult.java
```

## 判题流程

1. 用户提交代码。
2. 后端保存 submission 记录，状态为 JUDGING。
3. 根据题目取出所有测试用例（run 仅取示例用例；submit 取全部用例）。
4. 对每个用例：
   - 构造完整可执行代码（用户函数 + 输入读取 + 输出打印）。
   - 调用现有 CodeRunService 创建并执行任务。
   - 同步等待任务结果（轮询最多 30 秒）。
   - 比对实际输出与 expected_output（trim，按行比较）。
5. 汇总所有用例结果：
   - 全部通过 -> ACCEPTED
   - 任一 WRONG_ANSWER -> WRONG_ANSWER
   - 任一 RUNTIME_ERROR/COMPILE_ERROR/TLE/MLE -> 取优先级最高的错误状态
6. 更新 submission 记录并返回结果。

## 运行代码模板策略

由于不同语言代码结构差异大，题目表 `function_signature` 仅做前端展示。示例题目采用标准输入输出（stdin/stdout）模式：
- 后端提供测试用例 input
- 用户代码从标准输入读取，输出到标准输出
- 这样同一道题可以跨语言使用相同测试用例

示例题目：两数之和（A + B）

## 前端页面

新增页面：
- `/questions` 题目列表页
- `/question/:id` 题目详情做题页

新增 API 文件：
- `src/api/question.ts`

列表页展示：标题、难度、通过状态。详情页三栏布局：左侧题目描述，右侧上方代码编辑器，右侧下方运行/提交结果与提交历史。

## 安全与限制

- 接口登录拦截复用 SaToken。
- 代码执行仍走 Docker 隔离，复用现有 Worker 执行能力。
- 提交代码长度限制 65535 字符。
- 每个用例执行时间限制由题目表控制。

## 依赖

- 后端复用现有 MyBatis-Plus、SaToken、RabbitMQ、Docker 执行链路。
- 前端复用现有 CodeEditor.vue、axios、vue-router、pinia。

## 下一步

进入实现阶段，按以下顺序：
1. 编写数据库表 SQL
2. 后端 entity/mapper/service/controller
3. 判题逻辑
4. 前端页面与 API
5. 编译运行验证
