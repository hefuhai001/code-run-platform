# Code Run Platform 前端项目

> 基于 Vue 3 + TypeScript + Tailwind CSS v4 + Ant Design Vue 的代码运行平台前端应用。用户可在线编写、运行多种编程语言代码，并查看运行结果。

---

## 一、项目背景

Code Run Platform 是一个面向开发者、学生和算法练习者的在线代码运行平台。前端负责提供直观的代码编辑器、任务提交、执行状态展示、用户认证与权限管理等功能。项目强调简洁、高效、可维护的代码结构，采用现代化前端技术栈构建。

## 二、功能特性

- **在线代码编辑**：基于 CodeMirror 6，支持 C/C++、Go、Java、JavaScript、Python、Rust、Markdown 等语言语法高亮。
- **多语言运行**：向后端提交代码任务，实时查看运行状态与结果输出。
- **用户认证**：支持用户名/邮箱 + 密码登录，或邮箱验证码登录。
- **滑块验证码**：注册与邮箱验证码登录前需完成滑块拼图验证，防止恶意刷接口。
- **邮箱验证码**：通过邮件发送 6 位数字验证码，5 分钟内有效。
- **状态管理**：基于 Pinia + `pinia-plugin-persistedstate` 持久化用户登录态。
- **响应式布局**：基于 Tailwind CSS v4，适配桌面与主流移动设备。
- **统一主题**：品牌主色 `#7f4728`，通过 CSS 变量与 Ant Design Vue ConfigProvider 统一管理。

## 三、技术栈选型

| 领域 | 技术 |
|------|------|
| 框架 | Vue 3.5（Composition API + `<script setup>`） |
| 语言 | TypeScript 6 |
| 构建工具 | Vite 8 |
| 状态管理 | Pinia 3 + pinia-plugin-persistedstate |
| 路由 | Vue Router 4 |
| UI 组件库 | Ant Design Vue 4 |
| 图标 | @ant-design/icons-vue |
| 样式方案 | Tailwind CSS v4（原生 CSS 配置，无需 `tailwind.config.ts`） |
| 代码编辑器 | CodeMirror 6 |
| HTTP 客户端 | Axios |

## 四、环境搭建

### 前置依赖

- Node.js 18+
- pnpm 9+（推荐）或 npm 10+

### 安装步骤

```bash
cd frontend
pnpm install
```

### 开发启动

```bash
pnpm dev
```

默认监听 `http://localhost:5173`，并代理 `/api` 到后端服务。

### 生产构建

```bash
pnpm build
```

构建产物输出到 `frontend/dist/`。

## 五、目录结构

```
frontend/
├── public/              # 静态资源（不经过构建）
├── src/
│   ├── api/             # API 接口与 axios 实例封装
│   ├── components/      # 全局/通用组件
│   ├── router/          # Vue Router 路由配置
│   ├── stores/          # Pinia 状态管理模块
│   ├── views/           # 页面级组件
│   ├── App.vue          # 根组件（含 ConfigProvider 主题配置）
│   ├── main.ts          # 应用入口
│   └── style.css        # 全局样式 + Tailwind v4 主题配置
├── index.html
├── package.json
├── tsconfig.json
├── vite.config.ts
└── README.md
```

## 六、开发流程规范

1. **功能开发前**：确认需求是否涉及 UI/UX 调整；若新增页面或复杂组件，优先在 `components/` 中拆分可复用部分。
2. **API 调用**：统一使用 `src/api/` 下封装的方法，不直接 import axios。
3. **状态管理**：
   - 用户态统一走 `useUserStore`
   - 禁止在组件中直接读写 `localStorage` 或 `sessionStorage`
4. **路由跳转**：
   - 登录/注册为公开路由
   - 非公开路由由 `router.beforeEach` 统一拦截
5. **提交代码前**：
   - 运行 `pnpm build` 确保 TypeScript 类型检查与生产构建通过
   - 运行 `pnpm run lint`（若已配置）

## 七、代码风格要求

- 使用 **Composition API + `<script setup>`** 编写所有 Vue 组件。
- 类型优先：接口、API 返回、Props 尽量使用 TypeScript 类型，避免 `any`。
- 组件 Props 使用显式类型定义，避免运行时隐式推断。
- 命名规范：
  - 组件文件：PascalCase，如 `SliderCaptchaModal.vue`
  - 组合式函数：camelCase 前缀 `use`，如 `useUserStore`
  - 工具函数：camelCase，如 `formatDate`
- 导入顺序：Vue 核心 → 第三方库 → 类型/接口 → 项目内部模块 → 样式。

## 八、组件设计原则

1. **单一职责**：每个组件只做一件事，复杂页面拆分为视图组件与功能组件。
2. **Props 向下、Events 向上**：组件通信优先使用 `props` 与 `emit`，避免跨层级直接修改 store。
3. **可复用优先**：
   - 滑块验证码弹窗已封装为 `SliderCaptchaModal.vue`，Login 与 Register 复用该组件。
   - 表单输入、按钮、消息提示优先使用 Ant Design Vue 组件。
4. **样式最小化**：
   - 优先使用 Tailwind CSS 工具类。
   - 仅当涉及复杂定位、拖拽动画或无法工具类化时，才在组件内使用 `<style scoped>`。
5. **响应式**：移动端与桌面端使用 Tailwind 断点（如 `sm:md:lg:`）保证一致性。

## 九、提交规范

推荐使用 Conventional Commits：

```
<type>(<scope>): <subject>
```

常见类型：

| 类型 | 含义 |
|------|------|
| feat | 新功能 |
| fix | 修复 Bug |
| docs | 文档更新 |
| style | 样式调整（不影响功能） |
| refactor | 重构 |
| perf | 性能优化 |
| test | 测试相关 |
| chore | 构建/工具链改动 |

示例：

```bash
git commit -m "feat(auth): 添加邮箱验证码登录"
git commit -m "fix(api): 修复 axios 401 未清空登录态"
```

## 十、测试要求

- 当前项目以手动验证为主，关键流程需在提交前完成回归：
  1. 登录（密码 / 邮箱验证码）
  2. 注册（含滑块验证与邮件发送）
  3. 代码运行任务提交与结果展示
  4. 刷新页面后登录态保持（验证 Pinia 持久化）
- 后续建议引入：
  - Vitest 单元测试（组合式函数、工具函数）
  - Playwright 端到端测试（登录、运行代码核心流程）

## 十一、部署流程

1. 执行 `pnpm build` 生成生产包。
2. 将 `dist/` 目录部署到 Nginx / CDN / 静态服务器。
3. 配置反向代理：将 `/api` 转发到后端服务地址。
4. 可选：开启 gzip、配置缓存策略、使用 HTTPS。

### Nginx 示例

```nginx
server {
  listen 80;
  server_name code-run.local;
  root /var/www/code-run-platform/frontend/dist;
  index index.html;

  location / {
    try_files $uri $uri/ /index.html;
  }

  location /api {
    proxy_pass http://localhost:8080;
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
  }
}
```

## 十二、主题与样式

- 主题色变量在 `src/style.css` 中通过 `@theme` 定义：
  - `--color-primary`: `#7f4728`
  - `--color-primary-dark`: `#6a3a22`
  - `--color-primary-light`: `#a36b4a`
  - `--color-primary-bg`: `#f8f2ed`
- Ant Design Vue 主题通过 `App.vue` 中的 `a-config-provider` 统一注入，确保按钮、输入框、链接等组件颜色一致。

## 十三、注意事项

- 不要直接操作 `localStorage`/`sessionStorage`，所有持久化需求通过 `pinia-plugin-persistedstate` 实现。
- 不要在 `auth.ts` 模块加载时创建 Pinia store，避免循环依赖；axios 拦截器在 `main.ts` 中初始化后配置。
- 滑块验证码相关组件依赖固定尺寸（280px 容器、50px 滑块），如需调整，请同步修改组件内常量与 Tailwind arbitrary classes。

---

如有问题，请联系项目维护者或提交 Issue。
