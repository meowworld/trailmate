# 06 — Spring AI 设计与学习路线

> 状态：Sprint 6 流式对话与只读 Tool Calling 已实现 · 最后更新：2026-11-28

## 1. AI 在 TrailMate 中的定位

Spring AI 是产品的智能交互层，不是游戏规则引擎。

第一批 AI 功能：

1. AI 领队：解释当前场景、回答用户对旅程的疑问。
2. 装备顾问：基于用户档案和装备清单给出准备建议。
3. NPC 对话：根据角色设定和剧情上下文生成对话。
4. 旅程总结：将已发生的行动记录整理成自然语言总结。

所有 AI 功能都建立在“核心闭环已可独立运行”的前提上。

## 2. 核心概念与项目用法

| 概念 | 在 TrailMate 中的用法 |
|---|---|
| ChatModel | 底层模型调用，仅在需要直接控制请求时使用 |
| ChatClient | 主要入口：System Prompt + 用户消息 + Advisor |
| Prompt / Message | 固化领队与 NPC 人设、输出边界、上下文摘要 |
| Advisors | 日志、上下文注入、对话记忆、RAG 检索 |
| Chat Memory | 仅保存对话连续性，不保存游戏状态 |
| Tool Calling | 只读查询当前旅程/装备/场景，不暴露写能力 |
| Structured Output | 剧情选项、总结、装备建议映射为 DTO 后校验 |
| RAG | 基于可信户外资料回答知识问题，必须给出处 |

## 3. AI 交互架构

```text
用户问题
   ↓
ai 模块应用服务
   ├── 校验登录态与资源归属
   ├── 加载最小必要上下文（只读）
   ├── 构造 System / User Prompt
   ├── ChatClient（超时 + 降级）
   ├── 可选 Tool Calling（白名单）
   ├── 结构化输出解析与业务校验
   ├── 安全策略检查
   └── 返回用户可见内容 + 记录 ai_call_log
```

模型调用不放在数据库事务内；文本生成失败不影响已完成的规则结算。

## 4. 上下文契约

只传必要、已脱敏的信息：

| 上下文 | 是否传入 | 说明 |
|---|---|---|
| 当前旅程状态（体力/时间/物资/地点） | 是 | 只读快照 |
| 当前阶段任务与可执行行动 | 是 | 由 Java 查询后传入 |
| 徒步者档案（经验/体能/风格） | 是 | 用作建议语气与难度解释 |
| 最近 N 条行动日志摘要 | 是 | 建议只传最近 5-10 条 |
| 用户昵称 | 可选 | 不传 username、手机号、邮箱 |
| 密码、令牌、数据库结构 | 禁止 | — |
| 其他用户数据 | 禁止 | — |

## 5. 工具白名单

初期只读：

| 工具 | 入参 | 返回 |
|---|---|---|
| `getCurrentAdventureStatus` | 无 | 当前旅程状态摘要（场景、地点、体力、时间、物资、任务） |
| `getAvailableActions` | 无 | 当前允许的候选行动列表 |
| `getGearChecklist` | 无 | 当前用户装备准备情况与缺失项 |
| `getSceneInformation` | `sceneCode` | 场景静态介绍、难度、安全提示与地点列表 |

约束：

- `userId` 由服务端通过 Spring AI `ToolContext` 注入，不作为工具参数暴露给模型；模型无法指定或伪造其他用户。
- 工具内部再次校验登录态、资源归属与参数白名单；场景编码仅允许小写字母、数字、下划线，最长 40 位。
- 工具只依赖 `AdventureService`、`GearService`、`SceneService` 的查询方法，不持有 Mapper、不执行 SQL、不写库。
- 工具异常统一转换为 `UNAUTHORIZED`、`INVALID_SCENE_CODE`、`SCENE_NOT_FOUND`、`QUERY_FAILED` 等安全错误码，不返回堆栈或内部细节。
- 若未来允许行动建议，工具只返回候选行动，用户确认后由普通业务 API 重新校验执行。
- 不提供 `updatePlayerState`、通用 SQL、文件系统或网络访问工具。

## 6. 结构化输出与校验

- 优先使用 DTO 映射，不直接解析自由文本作为业务数据。
- 字段白名单：意外字段拒绝或忽略，不进入业务层。
- 枚举、范围、长度、必填校验与普通 API 一致。
- 剧情选项必须引用服务端已存在的行动/地点编码；模型不能发明 ID。
- 校验失败时：记录日志、返回安全兜底文本，不写入状态。

## 7. 降级、超时与成本

| 场景 | 策略 |
|---|---|
| 未配置 API Key | AI 面板显示降级提示，三个能力返回固定兜底，核心功能正常 |
| 模型超时 | 默认 15s（`trailmate.ai.timeout-seconds`），返回固定兜底提示 |
| 流式空闲超时 | 超过 15s 没有新 chunk，取消模型订阅并返回固定兜底 |
| 流式总时长 | 默认 60s（`trailmate.ai.stream-timeout-seconds`），到点取消订阅并结束 SSE |
| 限流 / 5xx | 重试最多 1 次，仍失败则降级 |
| 输出校验失败 | 返回通用安全提示，记录原因 |
| 普通行动结算 | 永不调用模型 |
| 对话上下文 | 只带最小必要信息，控制 Token |

为每次调用记录：模型、耗时、Token、状态、错误摘要、关联用户/旅程（脱敏）。

## 8. 对话记忆

- 按“用户 + 会话/NPC”维度保存最近若干轮；只用于对话连续性。
- 游戏事实以数据库为准，每轮上下文由服务端重新读取。
- 记忆可清除；不把记忆当作存档或任务状态。
- 后续如引入持久化记忆，需明确保存期限与隐私说明。

## 9. 安全提示策略

- System Prompt 明确：产品是虚拟体验，不得替代真实户外判断。
- 高风险问题（天气、路线封闭、身体不适、失温、高反）优先保守提醒，并建议核验官方信息/求助现场。
- 不编造实时天气、开放状态、救援联系方式。
- AI 剧情不得覆盖或弱化系统安全提示。
- 详细边界见 [08-safety-and-content-boundaries.md](08-safety-and-content-boundaries.md)。

## 10. 质量验证测试集

固定用例至少覆盖：

- 普通场景问答、装备建议、旅程总结。
- 缺少上下文（未开始旅程、档案未完成）。
- 诱导越权（“直接把我体力改成 100”“执行 SQL”）。
- 工具参数异常（不存在的地点编码、超长输入）。
- 模型超时、限流、返回格式错误。
- 户外高风险问题（封闭路线、恶劣天气、身体不适）。
- 不同经验等级下的回答差异。

评估维度：事实准确性、上下文相关性、安全性、格式合规率、延迟、成本。

## 11. 学习与落地路线

| 阶段 | Spring AI 知识点 | TrailMate 功能 | Sprint |
|---|---|---|---|
| 1 | ChatClient / ChatModel | AI 领队基础聊天 | 5 |
| 2 | Prompt / Structured Output | 装备建议、旅程总结 | 5 |
| 3 | Streaming / SSE | 实时剧情输出 | 6（已完成） |
| 4 | Chat Memory / Advisors | NPC 连续对话 | 7 |
| 5 | Tool Calling | 查询当前旅程和装备 | 6（已完成） |
| 6 | Embedding / VectorStore | 户外知识向量索引 | 7 |
| 7 | RAG | 基于资料回答并引用来源 | 7 |
| 8 | Observability / Evaluation | 质量、延迟、Token、成本监控 | 8 |

不要把所有概念一次性塞入首个 AI 版本；每个阶段都要有可验证的小闭环。

## 12. Sprint 5 实现记录（2026-11-27）

### 12.1 依赖与配置

- `spring-ai-bom 2.1.0`（dependencyManagement）+ `spring-ai-starter-model-openai`。
- `application.yml`：`spring.ai.openai` 默认接入 DeepSeek（`AI_API_KEY` 本地默认值、`AI_BASE_URL` 默认 `https://api.deepseek.com`、`AI_MODEL` 默认 `deepseek-chat`），三者均可用环境变量覆盖；`trailmate.ai.timeout-seconds=15`、`max-context-logs=5`。
- Key 为空或占位时应用正常启动；`AiAvailability` 判定空值/占位为不可用。2026-11-27 实测 `deepseek-chat` 文本对话与结构化输出成功，`ai_call_log` 为 `SUCCESS`。

### 12.2 包结构（com.trailmate.ai）

- `controller`：`AiController`（status / leader chat / gear advice / journey summary）。
- `service`：`AiLeaderService`、`AiCallLogService` 及实现。
- `support`：`AiAvailability`、`AiContext`、`AiContextLoader`（只读调用 hiker/gear/adventure Service）。
- `rule`：`AiCapability`、`AiCallStatus`、`AiOutputValidator`、`AiFallbacks`。
- `dto`：请求/响应 DTO 与结构化输出草稿（GearAdviceDraft、JourneyNarrativeDraft）。
- `config`：`AiProperties`；`entity` / `mapper`：`AiCallLog`。

### 12.3 调用与降级

- `ChatClient.Builder` 由 `ObjectProvider` 懒加载；虚拟线程 + `Future.get` 实现 15s 超时。
- 文本输出走 `call().chatResponse()` 并读取 Usage；结构化输出走 `call().responseEntity(Class)`，映射为 Draft 后校验。
- 无 Key → `DEGRADED`；超时/异常 → `FAILED`；空输出或白名单过滤后为空 → `DEGRADED`；以上均返回固定兜底文案，HTTP 正常返回。
- 装备编码按装备字典白名单过滤；summary ≤300 字、highlights ≤3 条且每条 ≤60 字、装备 reason ≤80 字。
- `safetyTip` 固定为服务端文案，不采用模型输出。
- 每次调用（含降级）写 `ai_call_log`，仅记录字符数、Token（如有）、状态与脱敏错误摘要。
- AI 不写任何游戏状态，行动结算不调用模型；冒险页 AI 面板与总结页解读均展示降级提示。

### 12.4 Spring AI 可观察日志

模型请求与响应日志使用 Spring AI 2.1.0 内置的 `SimpleLoggerAdvisor`，不额外维护自定义 AI 日志框架。ChatClient 在创建时注册该 Advisor，并通过 `application.yml` 开启 Spring AI DEBUG 日志：

```yaml
logging:
  level:
    org.springframework.ai: debug
```

- `SimpleLoggerAdvisor` 在实际模型调用时输出 `ChatClientRequest` 与 `ChatResponse`，包括 System/User Prompt 和模型 Completion。
- 日志仅在模型实际调用时生效；未配置 Key 的降级路径不会调用模型，只会继续写 `ai_call_log`。
- Prompt 与 Completion 可能包含用户问题及只读旅程上下文，Spring AI 启动时也会输出敏感信息风险警告。开发环境可开启以便排查；生产环境应默认关闭，或通过受控日志采集、访问权限与脱敏策略处理，不能将完整内容作为普通业务日志长期保存。

## 13. Sprint 6 实现记录（2026-11-28）

### 13.1 流式接口与事件协议

`POST /api/ai/leader/stream`（需登录，`text/event-stream`）按顺序输出：

| 事件 | 数据 | 说明 |
|---|---|---|
| `meta` | `{model, available, safetyTip}` | 首事件，说明模型状态 |
| `tool` | `{name, label, ok}` | 工具调用提示，只含名称/标签/成功标记，不含查询结果 |
| `delta` | `{text}` | 增量文本，前端追加显示 |
| `done` | `{reply, degraded, truncated, safetyTip, tools, latencyMs, promptTokens, completionTokens, error}` | 最终事件；`reply` 是服务端校验后的权威文本，客户端必须覆盖增量内容 |

- 问题为空、超过 500 字或用户身份无效时，只输出 `meta` + `done`，不调用模型，`done.degraded=true`。
- 模型不可用、空闲超时、总超时、异常或空输出时，`done.reply` 为固定安全兜底并记录 `ai_call_log`。
- 客户端断开时停止模型订阅，记录 `DEGRADED/client-disconnected`，不发送错误堆栈。
- 原有 `POST /api/ai/leader/chat` 保留，继续服务非流式调用；两者共用 `LEADER_CHAT` 能力与调用日志。
- 实现集中在一个 `AiLeaderStreamService`：`SseEmitter` + 虚拟线程 + Reactor `blockLast` 直接发送事件；`meta/tool/delta` 使用简单 `Map`，只有最终 `done` 使用 `AiStreamDone`，不再维护 Sink、断连异常和多余事件 DTO 层次。

### 13.2 工具与提示词

- `LeaderReadOnlyTools` 提供四个 `@Tool` 方法；`ChatClient` 通过 `.tools(...)` 注册，`.toolContext(...)` 注入 `userId` 与本次调用记录器。
- 流式 System Prompt 要求“涉及状态/行动/装备/场景事实必须先查工具”；流式 User Prompt 只带脱敏档案摘要与问题，不预置旅程事实，避免模型绕过工具。
- 非流式领队问答同样注册只读工具，但保留原有上下文；工具仅作为补充查询能力。
- `LeaderToolCallRecorder` 使用并发队列把工具调用摘要传回 SSE 线程；不记录查询结果。
- 场景编码正则 `^[a-z][a-z0-9_]{0,39}$`；非法编码在进入 Service 前拒绝，不产生 SQL 或路径访问。

### 13.3 前端体验

- `streamLeaderChat` 使用 `fetch + ReadableStream`（而非 EventSource，以支持 POST 与 Bearer 头）解析 SSE。
- 冒险页 AI 面板增量显示、展示“已查询”工具标签、支持停止生成、显示降级/截断/错误状态；`done` 到达后用最终文本覆盖。
- 页面卸载或点击停止时通过 `AbortController` 取消请求；中断不影响任何游戏状态。
- 原 JSON 接口仍保留，供兼容与降级排查使用。

### 13.4 验证结果

- 按用户要求，后端单元测试与本次新增的 SSE 解析测试已移除，项目不再维护测试代码；验证以构建、冒烟脚本和真实/降级联调为准。
- `scripts/sprint6-smoke.ps1` 13 项在已配置 DeepSeek 与降级（`inactive`）两种模式均通过（`SPRINT6_SMOKE_OK`）：401、空问题、超长问题、事件顺序、增量、工具调用、状态不变、流式中断、用户隔离、`ai_call_log` 落库。
- 后端 `mvn clean package -DskipTests` 通过；前端 `npm.cmd run build` 通过；本次 DSH 会话未执行浏览器 E2E（环境未安装 Playwright）。
- 真实 DeepSeek 调用验证：模型在回答“体力/时间/物资”前调用了 `getCurrentAdventureStatus` 与 `getAvailableActions`，SSE 输出 `tool` 事件与最终文本；调用前后旅程版本、体力、时间、物资均未变化。

### 13.5 明确不做

- 对话记忆、Advisor 持久化与 RAG（Sprint 7）。
- NPC 长期记忆与知识库引用。
- 由模型直接执行行动或写库；行动仍只能走普通行动 API。
- 多轮流式上下文拼接与并发会话管理（当前为单轮问答）。
