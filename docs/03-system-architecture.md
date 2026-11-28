# 03 — 系统架构设计

> 状态：生效中 · 最后更新：2026-11-28

## 1. 总体架构

第一版采用前后端分离 + 单服务应用，功能按包目录划分。

```text
Vue 3 Web (trailmate-web)
   │ HTTP / JSON / SSE
   ▼
Spring Boot 4.2 单服务（trailmate-server）
   ├── system       用户、认证、健康检查
   ├── hiker        徒步者档案
   ├── gear         装备与行前准备      [已完成]
   ├── adventure    旅程、行动、状态机  [已完成]
   ├── event        任务、事件、NPC 静态资料 [已完成]
   └── ai        AI 状态、流式领队、只读工具、建议与降级 [已完成]
   │
   ├── MyBatis-Plus
   ▼
MySQL 8

ai 模块 ── OpenAI-compatible API / 其他模型供应商（只读工具 + SSE）
```

### 当前实现状态

| 包目录 | 状态 | 说明 |
|---|---|---|
| com.trailmate.common | 已实现 | `Result`、`ErrorCodes`、`BizException` |
| com.trailmate.system | 已实现 | 注册、登录、登出、当前用户、登录日志、健康检查 |
| com.trailmate.hiker | 已实现 | 档案查询、创建、更新 |
| com.trailmate.config / handler | 已实现 | 启动类、SaToken 拦截、OpenAPI、全局异常 |
| com.trailmate.gear | 已实现 | 装备目录、准备清单、必需项检查 |
| com.trailmate.adventure | 已实现 | 场景、路线相册、开始旅程、行动结算、日志、暂停/继续/结束 |
| com.trailmate.event | 已实现 | 任务进度、地点事件、NPC 静态资料 |
| com.trailmate.ai | 已实现 | AI 状态、SSE 流式领队、只读工具、装备建议、旅程解读与降级；工具只读，不写状态 |

## 2. 为什么采用单服务、按功能分包

- 当前目标是学习 Spring AI 并交付可用产品，不需要承担微服务或多模块构建的复杂度。
- 用户、档案、装备、旅程之间存在紧密事务关系，单进程内调用最简单。
- 功能边界通过 `com.trailmate.<feature>` 包目录划分，每个功能包内部保持 controller / service / mapper / dto / rule 分层。
- 本地开发、调试、部署和测试更简单；未来出现明确需求再拆模块或服务。

## 3. 工程结构

```text
trailmate/
├── trailmate-server/
│   ├── pom.xml                        # 单模块 Spring Boot 服务
│   └── src/
│       ├── main/java/com/trailmate/
│       │   ├── TrailMateApplication.java
│       │   ├── common/                # 统一响应、异常、常量
│       │   ├── config/                # SaToken、OpenAPI 等全局配置
│       │   ├── handler/               # 全局异常处理
│       │   ├── system/                # 用户、认证、登录日志、健康检查
│       │   ├── hiker/                 # 徒步者档案
│       │   ├── gear/                  # 装备与行前准备
│       │   ├── adventure/             # 冒险引擎：场景、旅程、行动、日志
│       │   ├── event/                 # 任务、事件、NPC 静态资料
│       │   └── ai/                    # AI 状态、流式领队、只读工具、建议与降级
│       ├── main/resources/application.yml
│       └── (按用户要求不保留单元测试目录)
├── trailmate-web/
├── database/
├── docs/
├── prompts/
└── scripts/
```

### 包职责

- `com.trailmate.common`：统一响应、异常、常量、基础工具；避免堆放业务逻辑。
- `com.trailmate.config` / `com.trailmate.handler`：全局配置（SaToken、OpenAPI）与异常处理。
- `com.trailmate.system`：用户、认证、登录日志、健康检查。
- `com.trailmate.hiker`：徒步者档案。
- `com.trailmate.gear`：装备定义、用户装备准备、旅程物资库存。
- `com.trailmate.adventure`：旅程实例、玩家状态、行动规则和存档。
- 路线相册：图片元数据存 `adventure_location_photo`；`visited/current/explored` 由 Java 根据实例与行动日志计算后随旅程视图返回，浏览器不自行推断。
- `com.trailmate.event`：任务进度、地点一次性事件、NPC 静态资料；adventure → event 单向依赖。
- `com.trailmate.ai`：AI 可用性、领队问答、装备建议、旅程解读与降级；只读上下文，不写游戏状态（Sprint 5 基础版）。
- `TrailMateApplication`：启动类，负责装配与 Mapper 扫描。

## 4. 依赖方向

```text
TrailMateApplication（com.trailmate）
 ├── config / handler
 ├── system
 ├── hiker
 ├── gear
 ├── adventure
 ├── event
 └── ai

各功能包 ──> common
```

规则：

- 功能包之间通过 Service 接口协作，不直接引用对方 Mapper；公共能力下沉到 `common`。
- `TrailMateApplication` 是唯一装配入口，负责启动与 `@MapperScan` 显式列包。
- 每个功能包保持 controller / service / mapper / dto / rule 一致的目录分层。

## 5. 请求链路（当前）

```text
浏览器
  → Vite dev server /api 代理
  → SaToken 拦截器（/api/** 默认登录，白名单开放）
  → Controller（参数校验、只做 HTTP 适配）
  → Service（业务规则、事务边界）
  → Mapper（MyBatis-Plus）
  → MySQL
  → Result<T> 统一响应
```

认证身份一律通过 `StpUtil.getLoginIdAsLong()` 获取，不接收客户端 userId。

## 6. 游戏引擎与 AI 的职责边界

### Java 游戏引擎负责

- 行动合法性校验。
- 体力、时间、物资等数值计算。
- 地点移动和路线节点校验。
- 任务进度和事件触发。
- 存档、事务和审计日志。
- 安全规则和不可执行行动的拦截。

### Spring AI 负责

- 自然语言理解和生成。
- AI 领队、NPC 对话。
- 把自然语言意图转换为受控的行动建议。
- 在允许范围内调用只读或受控业务工具。
- 输出结构化剧情内容、解释和总结。
- 后续 RAG 检索户外知识资料。

### 禁止模式

- 模型直接返回 SQL 或修改数据库。
- 将模型生成的体力、位置、任务状态作为最终状态写入。
- 将完整用户资料、令牌或数据库结构发给模型。
- 核心流程依赖模型可用性。

## 7. 冒险状态模型（已实现）

```text
POST /adventures ──> ACTIVE ──pause──> PAUSED
                       │  <──resume──┘
                       ├──reach end──> COMPLETED
                       └──abort───────> ABORTED
```

- 不存在 `PREPARING` 状态：行前准备是独立的装备清单流程（`/preparation`），开始旅程即进入 `ACTIVE`。
- 同一用户在同一场景最多一个 `ACTIVE` 或 `PAUSED` 实例。
- 状态迁移由服务端校验，非法迁移返回响应体 `code=409`。
- 每个实例维护 `version` 乐观锁字段，行动结算时校验版本；行动同时递增实例与玩家状态的 `version`，而 pause/resume/end 只做状态 CAS、不递增版本，保证客户端 `expectedVersion` 始终来自 `playerState.version`。
- 行动请求携带 `requestId` 作为幂等键，重复提交返回首次结果。

## 8. 事务与并发

执行行动建议流程：

1. 根据登录身份加载活动旅程。
2. 校验旅程归属、状态和实例版本。
3. 校验行动是否在当前地点/状态下允许。
4. Java 规则引擎计算状态变化。
5. 追加行动日志并更新玩家状态。
6. 提交事务后返回服务端计算结果。

补充：

- 模型生成的文本在事务外进行，避免长时间模型调用占用数据库事务。
- 行动日志采用追加写入，不更新历史记录。
- 并发冲突优先返回响应体 `code=409` 并提示刷新，不静默覆盖。

## 9. 部署与运行（本地）

```text
MySQL 127.0.0.1:3306/trailmate
后端  http://localhost:18080
前端  http://localhost:5173  （/api 代理到 18080）
```

- 本机 Windows 保留 TCP 端口范围 8071-8270，8080 无法绑定，因此本地默认后端端口为 18080。
- 数据库结构由 `database/` 下版本化 SQL 手动执行，不使用 Flyway。
- 当前为单实例本地部署，不引入 Redis、消息队列或注册中心。
- 生产部署方案在 Sprint 8 评估，最低要求：HTTPS、独立数据库账号、最小权限、日志脱敏。
