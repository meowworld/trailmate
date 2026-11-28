# 04 — 技术选型与版本基线

> 状态：生效中 · 最后更新：2026-11-28
> 原则：以本机实际构建通过、Maven Central / npm 可解析的版本为准；升级需验证后更新本文。

## 1. 后端

| 技术 | 实际版本 / 组件 | 用途 | 状态 |
|---|---|---|---|
| JDK | 21（本机 21.0.12.1） | 运行环境与编译 | 已验证 |
| Spring Boot | 4.2.0 | 应用基础框架 | 已验证 |
| Maven | 本机 3.6.3（推荐 3.9.x） | 构建 | 已验证 3.6.3 可构建 |
| MySQL | 8.4.7 | 业务数据与存档 | 已验证 |
| MyBatis-Plus | 3.5.18（`mybatis-plus-spring-boot4-starter`） | ORM / Mapper 增强 | 已验证 |
| SaToken | 1.46.0（`sa-token-spring-boot4-starter`） | 认证与登录态 | 已验证 |
| spring-security-crypto | Boot 管理版本 | BCrypt 密码哈希 | 已验证 |
| SpringDoc | 3.2.1（`springdoc-openapi-starter-webmvc-ui`） | OpenAPI / Swagger UI | 已验证 |
| MySQL Connector/J | Boot 管理版本 | JDBC 驱动 | 已验证 |
| Spring AI | 2.1.0（BOM） | LLM、ChatClient、Tools、Memory、RAG | 已验证（Sprint 5 ChatClient / 结构化输出；Sprint 6 SSE 流式与 Tool Calling） |
| Spring Boot Actuator | 未引入 | 健康与指标 | 后续评估 |

### 关键注意点

- Spring Boot 4 使用 `spring-boot-starter-webmvc`，不要误用旧版 `spring-boot-starter-web`。
- MyBatis-Plus 必须使用 Boot 4 Starter `mybatis-plus-spring-boot4-starter`。
- 不使用完整 Spring Security 过滤链：认证由 SaToken 拦截器负责，仅引入 `spring-security-crypto` 做 BCrypt。
- 不使用 Flyway：数据库脚本位于 `database/`，按 `V1__xxx.sql`、`V2__xxx.sql` 手动执行。
- 数据库驱动由单服务 `trailmate-server` 以 runtime 引入，业务代码不直接依赖 JDBC。
- 构建前确认 `JAVA_HOME` 指向 JDK 21；本机默认 `java` 可能是 17。

## 2. 前端

| 技术 | 实际版本 | 用途 |
|---|---|---|
| Node.js | 24.x（本机 24，`engines` 要求 `^22.18.0 || >=24.12.0`） | 开发环境 |
| npm | 11.x | 包管理（注意下方限制） |
| Vue | 3.5.x | UI 框架 |
| TypeScript | ~6.0 | 类型系统 |
| Vite | 8.x | 构建与开发服务器 |
| Vue Router | 5.x | 路由与守卫 |
| Pinia | 4.x | 状态管理 |
| Element Plus | 2.14.x | 基础 UI 组件 |
| Axios | 1.x | HTTP 客户端 |
| Vitest | 4.x | 前端测试工具（当前保留既有测试，不新增测试代码） |

版本以 `trailmate-web/package.json` 为准；本文只记录大版本基线。

### 前端约定

- 开发代理：`/api` → `http://localhost:18080`。
- 可选本地代理覆盖：`TRAILMATE_API_TARGET=http://localhost:18081`，用于并行启动验证实例；默认仍为 18080。
- 令牌存储键：`trailmate_token`；请求自动加 `Authorization: Bearer`。
- 服务器返回的旅程状态是权威数据，前端不能自行计算最终数值。
- 当前 Element Plus 全量引入，构建有 >500kB chunk 警告；Sprint 8 评估按需引入。
- 路线相册使用前端 `public/scenes/<scene>/` 下的 WebP/MP4 静态资源；数据库只保存路径，不保存二进制。
- 非移动动作萌图使用前端 `public/actions/tsunade/` 下的本地 WebP；动作映射在 `src/data/actionMoments.ts`，不进入 Java 游戏规则。

### 本机环境注意事项

- PowerShell 执行策略会阻止 `npm.ps1`，统一使用 `npm.cmd`。
- npm 11 存在 peer 解析 `edgesOut` 问题，安装使用 `--legacy-peer-deps`。
- 运行中的后端 jar 在 Windows 上被锁定，重新构建前需先停止进程。
- Windows PowerShell 5.1 读取无 BOM 的 UTF-8 脚本会乱码；`.ps1` 使用带 BOM 的 UTF-8。

## 3. 模型供应商（Sprint 5 已接入 DeepSeek）

当前接入 DeepSeek（OpenAI-compatible Chat Completions），默认模型 `deepseek-chat`，配置通过环境变量覆盖：

| 环境变量 | 说明 | 默认值 | 必填 |
|---|---|---|---|
| `AI_API_KEY` | 模型密钥 | `trailmate-ai-inactive`（降级） | 使用 AI 时必填 |
| `AI_BASE_URL` | OpenAI-compatible Base URL | `https://api.deepseek.com` | 是 |
| `AI_MODEL` | 模型名称 | `deepseek-chat` | 是 |

已验证与待确认：

- 已实测：文本对话与结构化输出（装备建议、旅程解读）成功，`ai_call_log` 记录为 `SUCCESS`。
- 待验证：更多输入下的结构化输出稳定性、限流与计费策略、Sprint 7 的 Memory/RAG 组件。

将 Key 置为空或 `trailmate-ai-inactive` 时应用仍可正常启动，核心闭环不依赖模型。

Sprint 5 实测：未配置真实 Key（占位/空）时 `GET /api/ai/status` 返回 `available=false`、模型 `inactive`，四个 AI 接口返回 `degraded=true` 并照常写 `ai_call_log`；配置 DeepSeek 后状态为 `available=true`、`deepseek-chat`，领队问答 `degraded=false`。

## 4. 数据库配置

数据库连接由 `trailmate-server/src/main/resources/application.yml` 中的环境变量占位符读取，启动前设置 `TRAILMATE_DB_URL`、`TRAILMATE_DB_USERNAME` 和 `TRAILMATE_DB_PASSWORD`。其中只有密码必须显式提供，禁止把真实密码写入仓库。

AI 密钥只通过 `AI_API_KEY` 环境变量注入，`application.yml` 仅保留不可用的占位默认值，见第 3 节。

## 5. 第一版不引入

- 微服务注册中心、Kafka、Redis 集群、Kubernetes。
- 独立向量数据库（RAG 初期先用简单 VectorStore 方案）。
- 完整后台 CMS、支付、地图/GPS SDK。
- 任何为了“看起来高级”而增加的中间件。

后续只有在出现明确业务需求、且能说明成本与收益时再引入。

## 6. 升级策略

- 主版本升级（Spring Boot、Spring AI、Vue）需单独立项，先建分支验证。
- 补丁版本可评估升级，但必须重新运行后端构建、前端构建和冒烟脚本。
- 每次升级后更新本文版本表与 `TrailMate_Project_Plan.md` 的决策记录。
