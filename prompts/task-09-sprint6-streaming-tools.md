# Task 09 — Sprint 6：流式对话与只读 Tool Calling

请先阅读 `AGENTS.md`、`docs/06-spring-ai-design.md`、`docs/10-api-and-state-design.md`、`docs/11-testing-strategy.md`、`docs/08-safety-and-content-boundaries.md`。

## 前置条件

- Sprint 5（Spring AI 基础接入）已完成：AI 状态、领队问答、装备建议、旅程解读与 `ai_call_log` 可用。
- 已有 DeepSeek Chat 配置；未配置时也必须能启动并降级。
- Java 21、Maven 3.9、Node 24、MySQL 8 可用；后端本机端口 18080。

## 任务目标

在 Sprint 5 的 AI 能力上增加 SSE 流式输出与只读工具调用，让 AI 领队通过服务端工具查询权威游戏事实；工具不能写库，流式中断/超时不影响游戏状态。

## 明确的非目标

- 不做对话记忆、Advisor 持久化、RAG 与知识库引用（Sprint 7）。
- 不做 NPC 长期记忆与多轮会话管理。
- 不提供 `updatePlayerState`、通用 SQL、文件系统或网络访问工具。
- 不改变行动结算与游戏状态规则；模型永远不能直接执行行动。

## 业务规则

- 新增 `POST /api/ai/leader/stream`（需登录，`text/event-stream`）：
  - 事件顺序：`meta →（tool）→ delta → done`。
  - `meta`：模型名、可用性、安全提示。
  - `tool`：工具名、展示标签、成功标记；不返回查询结果。
  - `delta`：增量文本。
  - `done`：服务端最终校验文本、降级/截断标记、安全提示、工具标签、耗时、Token、可展示错误说明。
- 参数：`message` 1-500 字；空/超长在流内返回 `done.degraded=true`，不调用模型。
- 超时：空闲 15s、总时长默认 60s；超时取消模型订阅并返回固定安全兜底。
- 客户端断开：立即取消模型订阅，记录 `DEGRADED/client-disconnected`，不改变状态。
- 只读工具：
  - `getCurrentAdventureStatus`：当前旅程状态、任务与叙事。
  - `getAvailableActions`：当前候选行动。
  - `getGearChecklist`：当前用户装备完成度与缺失项。
  - `getSceneInformation(sceneCode)`：场景静态信息；编码白名单 `^[a-z][a-z0-9_]{0,39}$`。
- 权限：`userId` 只能由服务端 `ToolContext` 注入，禁止作为工具参数；工具内部再次校验登录态与归属。
- 异常：工具返回 `UNAUTHORIZED` / `INVALID_SCENE_CODE` / `SCENE_NOT_FOUND` / `QUERY_FAILED` 等安全错误码，不暴露堆栈、SQL、密钥或供应商细节。
- 日志：流式调用复用 `ai_call_log` 的 `LEADER_CHAT` 能力，仅记录元数据，不保存对话原文。
- 前端：`fetch + ReadableStream` 解析 SSE；支持增量显示、工具标签、停止生成、降级/截断/错误提示；`done.reply` 覆盖增量内容；页面卸载时取消请求。

## 技术约束

- 继续使用 `spring-ai-bom 2.1.0` 与现有 OpenAI-compatible 配置，不新增中间件或数据库表。
- SSE 使用 Spring MVC `SseEmitter`（非 WebFlux）；模型流在服务端虚拟线程中消费。
- `ChatClient` 通过 `AiChatClientFactory` 复用；`ToolContext` 为服务端注入，不进入工具 schema。
- 工具只依赖 `AdventureService`、`GearService`、`SceneService` 的查询方法，不直接引用 Mapper。
- 新增配置 `trailmate.ai.stream-timeout-seconds`（默认 60）。
- 保留 `POST /api/ai/leader/chat` 以兼容非流式调用；两者共享 `LEADER_CHAT` 调用日志能力。

## 实施步骤

1. 新增只读工具、工具上下文、调用记录器与工具结果 DTO。
2. 新增 SSE 事件 DTO、Sink 抽象、流式服务与 Controller 端点。
3. 前端 `ai.ts` 增加 SSE 解析；冒险页 AI 面板改为流式展示。
4. 不新增单元测试代码；用构建、`scripts/sprint6-smoke.ps1` 与真实/降级联调验证。
5. `scripts/sprint6-smoke.ps1`：401、参数校验、事件顺序、工具调用、状态不变、中断、用户隔离、日志落库。
6. 构建、Sprint 4/5 回归、真实 DeepSeek 与降级模式冒烟。
7. 同步 `docs/06`、`docs/09`、`docs/10`、`docs/11`、README、总纲与任务卡索引。

## 验收标准

- [x] 模型可用时真实流式输出，模型在回答游戏事实前调用只读工具。
- [x] 模型不可用时 SSE 正常返回 `available=false` 与固定兜底，不调用模型。
- [x] 工具不写库；非法参数、越权、非本人数据被拒绝。
- [x] 流式完成、客户端中断、超时后旅程状态与 `version` 不变。
- [x] `scripts/sprint6-smoke.ps1` 在可用/降级两种模式全部通过（`SPRINT6_SMOKE_OK`）。
- [x] 后端构建、前端构建与 Sprint 6 冒烟通过；按用户要求不保留单元测试代码。
- [x] Sprint 4/5 冒烟回归通过；文档同步。

## 最终汇报

- 新增/修改文件与模块。
- SSE 事件协议、工具白名单、权限与超时设计。
- 实际命令与真实结果（构建、单测、冒烟、真实模型/降级模式）。
- 已知限制与 Sprint 7 衔接点。
