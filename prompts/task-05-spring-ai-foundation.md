# Task 05 — Sprint 5：Spring AI 基础接入（AI 领队与降级）

请先阅读 `AGENTS.md`、`docs/04-technology-stack.md`、`docs/06-spring-ai-design.md`、`docs/08-safety-and-content-boundaries.md`、`docs/10-api-and-state-design.md`、`docs/11-testing-strategy.md`。

## 前置条件

- Sprint 4（任务、事件与 NPC）已完成：旅程总结接口与总结页可用。
- 本机 Maven 本地仓库已缓存 `spring-ai-bom 2.1.0` 与 `spring-ai-starter-model-openai 2.1.0`。

## 任务目标

在不影响既有核心闭环的前提下接入 Spring AI：新增 AI 状态、AI 领队聊天、装备建议与旅程解读三个能力；未配置模型时全部降级，调用记录落库，输出经过校验。

## 明确的非目标

- 不做流式 SSE、Tool Calling、Chat Memory、RAG（Sprint 6-7）。
- 不做 NPC 连续对话与对话记录表。
- AI 不写任何游戏状态；行动结算永不调用模型。

## 业务规则

- 配置：`AI_API_KEY`、`AI_BASE_URL`、`AI_MODEL` 环境变量；未配置 Key 时应用必须正常启动，`GET /api/ai/status` 返回 `available=false`。
- 能力与接口：
  - `GET /api/ai/status`：可用性、能力列表、降级提示（需登录）。
  - `POST /api/ai/leader/chat`：AI 领队问答，入参 `message`（1-500 字）。
  - `POST /api/ai/gear/advice`：装备建议（结构化输出：summary + 白名单装备编码引用 + safetyTip）。
  - `POST /api/ai/journey/summary`：基于指定旅程实例的 AI 旅程解读（结构化输出：summary + highlights + safetyTip）。
- 只读上下文：档案枚举、装备缺失项、旅程状态与最近 5 条日志摘要；禁止传密码、令牌、其他用户数据。
- System Prompt 必须声明：虚拟体验、不替代真实户外判断、不修改游戏状态、拒绝越权指令。
- 输出校验：文本长度上限；装备建议中的装备编码必须存在于装备字典，模型发明的编码剔除；校验失败返回兜底文案。
- 降级：无 Key / 超时 / 异常 / 校验失败均返回 `degraded=true` 与固定安全兜底文案，HTTP 正常返回，不改变任何游戏状态。
- 每次调用（含降级）写 `ai_call_log`：能力、模型、耗时、状态、错误摘要；不保存完整对话隐私内容。

## 技术约束

- pom 引入 `spring-ai-bom 2.1.0`（dependencyManagement）与 `spring-ai-starter-model-openai`。
- `application.yml` 使用占位默认值保证无 Key 可启动；AI 可用性由 `AiAvailability` 判断（空值或占位视为不可用）。
- 新增 `com.trailmate.ai` 功能包；`@MapperScan` 增加 `com.trailmate.ai.mapper`。
- AI 包通过 Service 接口读取 adventure / hiker / gear 数据（只读），不直接引用对方 Mapper。
- 超时默认 15s；模型调用不在数据库事务内。
- 新增 `database/V5__ai_call_log.sql`（可重复执行）。
- 前端：冒险页 AI 领队面板（不可用时明确提示）；总结页 AI 解读按钮与降级提示。

## 实施步骤

1. 创建任务卡并更新 pom / application.yml，验证无 Key 启动。
2. 编写并执行 V5 SQL。
3. 实现 ai 包：可用性、上下文加载、调用日志、三个能力与降级、输出校验。
4. 单元测试（可用性判断、输出校验）。
5. `scripts/sprint5-smoke.ps1`：状态、三能力降级、状态不变、用户隔离、调用日志落库。
6. 前端面板与总结页解读按钮，构建。
7. Playwright 降级 E2E 与 Sprint 1-4 回归。
8. 同步文档、任务卡与路线图。

## 验收标准

- [x] 未配置 Key 时后端可启动，核心闭环（Sprint 1-4）不受影响。
- [x] `GET /api/ai/status` 正确返回可用性与能力。
- [x] 三个 AI 能力在无 Key 时返回 `degraded=true` 与安全文案。
- [x] AI 调用前后冒险状态完全不变。
- [x] 每次调用写入 `ai_call_log`（含降级）。
- [x] 输出校验单元测试通过；后端打包成功。
- [x] 前端构建通过，降级 UI 正确，0 console error。
- [x] Sprint 1-4 冒烟回归通过；文档同步。

## 最终汇报

- 新增/修改文件与模块。
- V5 表、AI 配置与降级设计说明。
- 实际命令与真实结果（构建、测试、冒烟、E2E）。
- 已知限制与 Sprint 6 衔接点。
