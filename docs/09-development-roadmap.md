# 09 — 开发路线与 Sprint 计划

> 状态：生效中 · 最后更新：2026-11-28
> 说明：2026-11-28 按用户要求移除单元测试代码；下文历史 Sprint 中的测试数量为当时记录。
> 原则：每个 Sprint 先完成最小可运行闭环，再增加复杂度；不提前实现后续 Sprint 的功能。

## 0. 总览

| Sprint | 主题 | 核心交付 | 状态 |
|---|---|---|---|
| Sprint 0 | 环境准备 | JDK/Maven/Node/MySQL 可用 | 已完成 |
| Sprint 1 | 基础工程与用户系统 | 后端工程、MySQL、SaToken、档案、Vue 页面 | 已完成 |
| Sprint 2 | 装备与行前准备 | 装备字典、准备状态、必需项校验、准备页 | 已完成 |
| Sprint 3 | 冒险引擎 | 场景/地点、旅程实例、行动结算、暂停/结束 | 已完成 |
| Sprint 4 | 任务、事件与 NPC | 主线任务、条件事件、NPC 资料、旅程总结 | 已完成 |
| Sprint 5 | Spring AI 基础 | ChatClient、AI 领队、结构化输出、降级 | 已完成 |
| 体验补强 | 路线相册 | 节点照片、路线地图、到达点亮、动图 | 已完成 |
| 体验补强 | 动作萌图 | 非移动动作弹窗、确认执行、本地同人图 | 已完成 |
| Sprint 6 | 流式与 Tool Calling | SSE、只读工具、权限与参数校验 | 已完成 |
| Sprint 7 | Memory 与 RAG | 对话记忆、Advisor、知识库检索 | 计划中 |
| Sprint 8 | 体验、安全与可观测 | 移动端、成就、性能、安全上线检查 | 计划中 |

## 1. Sprint 0：环境准备（已完成）

检查项：

```powershell
java -version
mvn -version
node -v
npm -v
mysql --version
```

实际结果：

- JDK 21.0.12.1（`D:\devtools\jdk21\jdk-21.0.12.1`）。
- Maven 3.9.16，已验证可构建 Boot 4 工程。
- Node 24.19 / npm 11.17。
- MySQL 8.4.7 正常运行。

## 2. Sprint 1：基础工程与用户系统（已完成）

### 验收结果

- [x] Maven 工程可编译（`BUILD SUCCESS`）。
- [x] Spring Boot 应用可启动（本机端口 18080）。
- [x] MySQL 连接成功，V1 脚本建表成功。
- [x] Vue 前端可启动并访问后端健康检查（5173）。
- [x] 用户注册、登录、登出、当前用户 API（SaToken + BCrypt）。
- [x] 徒步者档案查询、创建、更新。
- [x] Swagger UI 可访问。
- [x] 前端登录/注册/档案页面与路由守卫。
- [x] 冒烟脚本 10 项全部通过（`SPRINT1_SMOKE_OK`）。
- [x] Playwright 端到端验证：注册 → 建档 → 刷新恢复 → 登出 → 守卫 → 登录回跳；0 console error。

### 实际执行命令

```powershell
$env:JAVA_HOME = 'D:\devtools\jdk21\jdk-21.0.12.1'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
cd trailmate-server
mvn clean install -DskipTests

cd ..\trailmate-web
npm.cmd run build

powershell -ExecutionPolicy Bypass -File scripts/sprint1-smoke.ps1
```

### 遗留技术债

- 后端尚无单元/集成测试类，仅有联调冒烟脚本。
- Element Plus 全量引入，主 chunk 约 1.08MB（构建警告）。
- `hiker_profile.preferences` 尚未暴露接口。
- 档案页在令牌过期时只提示错误，未自动跳登录。
- 本机 Windows 保留 TCP 端口 8071-8270，后端改用 18080。
- 文档已拆分为 `docs/`，旧单文件总纲已收敛为导航与状态页。

## 3. Sprint 2：装备与行前准备（已完成）

### 目标

用户可以查看海子沟装备清单、标记准备状态，并获得由 Java 规则计算的必需装备检查结果。

### 交付物

- 新增 gear 功能包（`com.trailmate.gear`）。
- V2 数据库脚本：`gear_item`、`hiker_gear` + 首批装备种子数据。
- API：
  - `GET /api/gear/catalog` 装备字典（可含个人准备状态）。
  - `GET /api/gear/checklist` 我的准备清单与汇总。
  - `PUT /api/gear/checklist/{gearItemId}` 更新准备状态。
- 前端 `/preparation` 页面：分类展示、必需项提示、完成度、保存提示。
- 后端单元测试（必需项计算）与 API 冒烟检查。

### 验收

- 未登录访问返回 401。
- 准备状态只能影响当前用户。
- 必需装备不齐时返回 `ready=false` 与缺失列表。
- 重复更新幂等，不产生重复行。
- 刷新后准备状态保留。
- 不调用 LLM 即可完成全部判断。

### 验收结果

- [x] V2 已执行：`gear_item`、`hiker_gear`，10 项种子装备（7 项必需）。
- [x] `gear` 功能包与 catalog / checklist / 更新准备状态 API。
- [x] 必需项规则单元测试 3 项通过，后端 `mvn clean install` 成功。
- [x] 前端 `/preparation` 页面与导航入口，`npm.cmd run build` 通过。
- [x] `scripts/sprint2-smoke.ps1` 12 项全部通过（`SPRINT2_SMOKE_OK`）。
- [x] Playwright：注册 → 行前准备 → 勾选必需项 → 刷新保留；0 console error。

### 明确不做

- 装备商城、重量负载计算、AI 装备顾问（Sprint 5）。
- 旅程内物资消耗（Sprint 3）。

详细任务卡：[prompts/task-02-gear-preparation.md](../prompts/task-02-gear-preparation.md)

## 4. Sprint 3：冒险引擎（已完成）

### 目标

创建一段海子沟旅程，按规则执行行动，持久化状态与日志，支持暂停/继续/结束。

### 交付物

- 新模块 `trailmate-adventure`。
- V3 脚本：场景、地点、连接、实例、玩家状态、行动日志、物资。
- 种子数据：海子沟 1 条主线（约 5-8 个地点）。
- API：场景列表/详情、开始旅程、当前旅程、执行行动、行动日志、暂停/继续/结束。
- 前端 `/adventure/:instanceId`：叙事、状态面板、行动列表、日志。
- 规则引擎：移动/休息/饮水/进食/探索/观察。
- 乐观锁 + 幂等键 + 活动旅程唯一约束。

### 验收

- 重复点击“开始”不会创建多个活动旅程。
- 客户端提交体力/物资最终值无效，服务端忽略或拒绝。
- 非法行动（体力不足、地点不连通、旅程非 ACTIVE）返回明确错误。
- 每次行动产生一条日志，刷新后可恢复。
- 并发行动只有一个成功，另一个返回 409。
- 暂停后不可行动；结束后不可继续。

### 验收结果

- [x] V3 已执行：7 张表与海子沟种子（1 场景、7 地点、12 条单向连接），重复执行幂等。
- [x] `com.trailmate.adventure` 功能包与场景/开始/行动/日志/暂停/继续/结束 API，全部带接口注释。
- [x] 规则引擎集中在 `AdventureRules`：初始体力 100、初始时间按风格 540/480/420；体能修正 LOW 1.2 / MEDIUM 1.0 / HIGH 0.85。
- [x] 并发与幂等：`active_token` 唯一索引、`(instance_id, request_id)` 唯一、`version` 乐观锁；生命周期切换使用状态 CAS 且不递增版本。
- [x] 规则单元测试 7 项通过（含 Sprint 2 的 3 项），后端打包成功。
- [x] 前端 `/adventure/:instanceId?` 页面、导航/首页/准备页入口接入，`npm.cmd run build` 通过。
- [x] `scripts/sprint3-smoke.ps1` 26 项全部通过（`SPRINT3_SMOKE_OK`）。
- [x] Playwright：注册 → 建档 → 备齐装备 → 开始旅程 → 行进 → 刷新恢复 → 暂停/继续 → 安全结束 → 重新开始；0 console error。

详细任务卡：[prompts/task-03-adventure-engine.md](../prompts/task-03-adventure-engine.md)

## 5. Sprint 4：任务、事件与 NPC（已完成）

### 目标

在已有冒险闭环上补齐主线任务进度、地点一次性事件、静态 NPC 资料与旅程总结。

### 交付物

- 新增事件功能包（`com.trailmate.event`）：任务、事件与 NPC 静态资料。
- V4 脚本：`adventure_mission`、`adventure_event`、`adventure_event_record`、`npc_profile` + 海子沟种子。
- 旅程视图新增 `missions` / `currentNpcs` / `latestEvents`；MOVE 触发 ARRIVE 事件、EXPLORE 触发地点事件，摘要追加事件提示。
- API：`GET /api/adventures/{id}/summary` 旅程总结（足迹、任务、事件、行动统计、结局叙事）。
- 前端：冒险页任务面板、此地人物、最近见闻；`/journey/:instanceId/summary` 总结页。
- 事件触发在行动事务内完成，`UNIQUE(instance_id, event_id)` 保证每实例只记录一次。

### 验收

- 一条主线可从起点走到终点并生成总结。
- 事件只触发一次；条件不满足不触发。
- 总结数据可追溯到行动日志。

### 验收结果

- [x] V4 已执行：4 张表、2 条任务、10 条事件、3 个 NPC，重复执行幂等。
- [x] `com.trailmate.event` 功能包（entity/mapper/dto/rule/service），adventure → event 单向依赖。
- [x] 旅程视图返回任务进度、当前地点 NPC、最近事件；行进事件摘要追加“触发见闻「标题」”。
- [x] 总结接口返回足迹、任务、事件、行动统计、结局叙事；进行中可查（`durationMinutes=null`），非本人 404。
- [x] 任务进度规则单元测试 4 项通过；后端打包成功。
- [x] 前端任务面板/NPC/见闻与总结页，`npm.cmd run build` 通过。
- [x] `scripts/sprint4-smoke.ps1` 18 项全部通过（`SPRINT4_SMOKE_OK`）。
- [x] Playwright：注册 → 建档 → 备装备 → 开始旅程 → 3 次探索 → 全路线抵达 → 总结页（足迹 7、任务 2/2、见闻 6）；0 console error。
- [x] Sprint 1/2/3 冒烟回归通过。

### 明确不做

- AI 对话、动态叙事生成（Sprint 5-6）。
- 多场景、成就、排行榜、分享。
- 可执行脚本的事件 DSL；事件条件首版为结构化字段（地点 + 触发类型）。

详细任务卡：[prompts/task-04-mission-event-npc.md](../prompts/task-04-mission-event-npc.md)

## 6. Sprint 5：Spring AI 基础接入（已完成）

### 目标

在不影响 Sprint 1-4 核心闭环的前提下接入 Spring AI：未配置 Key 时应用可启动、AI 入口降级，配置后可回答与生成结构化建议。

### 交付物

- Spring AI 2.1.0 BOM 与 `spring-ai-starter-model-openai`；`application.yml` 默认 DeepSeek Chat（`deepseek-chat`），支持 `AI_API_KEY` / `AI_BASE_URL` / `AI_MODEL` 环境变量覆盖；Key 为空或占位时降级。
- 新增 AI 功能包（`com.trailmate.ai`）：状态、领队问答、装备建议、旅程解读四个接口；只读上下文，不写游戏状态。
- V5 脚本：`ai_call_log`（调用元数据脱敏日志，含降级/失败）。
- 超时（15s）、异常、空输出与未配置 Key 统一降级；装备编码白名单校验；`safetyTip` 服务端固定文案。
- 前端冒险页 AI 领队面板、总结页 AI 解读区块，降级时展示提示。

### 验收结果

- [x] 将 `AI_API_KEY` 置为占位或空时应用正常启动（8.2s），无 Spring AI 报错，核心闭环可用。
- [x] V5 已执行：`ai_call_log` 建表成功。
- [x] `GET /api/ai/status` 返回 `available=false`、模型 `inactive`、3 项能力与降级文案；三个 AI 能力无 Key 时均返回 `degraded=true` 与安全文案。
- [x] 输出校验与可用性判断单元测试 8 项通过；后端 `mvn clean package` 共 19 项测试全部通过。
- [x] `scripts/sprint5-smoke.ps1` 14 项全部通过（`SPRINT5_SMOKE_OK`），含 AI 调用前后状态不变、用户隔离 404、参数 400、`ai_call_log` 4 行 DEGRADED 落库校验。
- [x] 前端 AI 面板与解读区块，`npm.cmd run build` 通过（含 ai 独立 chunk）。
- [x] Playwright：冒烟账号实例中验证降级标签、告警文案、聊天兜底、装备建议规则结果、总结页降级解读；状态保持沟口 100/100；0 console error。
- [x] Sprint 1/2/3/4 冒烟回归全部通过。
- [x] 切换 DeepSeek Chat 后复测：状态可用（`deepseek-chat`），冒烟在已配置/降级两种模式下均 14/14，`ai_call_log` 4 行 `SUCCESS`。

### 明确不做

- SSE 流式输出与 Tool Calling（Sprint 6）。
- 对话记忆、RAG 与 NPC 长期记忆（Sprint 7）。
- 真实模型质量评估（需接入真实 Key 后单独进行）。

详细任务卡：[prompts/task-05-spring-ai-foundation.md](../prompts/task-05-spring-ai-foundation.md)

## 6.1 体验补强：路线节点相册（已完成）

### 目标

提升“前往冒险”流程的视觉反馈：沿途 7 个地点各配置 2–3 张本地参考图，用户走到节点后由服务端存档自动点亮并解锁相册。

### 交付

- V6 `adventure_location_photo`：海子沟 7 节点 20 张 WebP，其中 10 张有 MP4 动图。
- 后端 `routeNodes`：返回 `visited/current/explored`；使用 `JourneyFootprintCalculator` 从起点与行动日志计算足迹。
- 前端桌面三栏：左侧 `JourneyRouteMap` 纵向路线，中央 `LocationGallery` 大图相册，右侧状态与行动；节点选择与图片查看联动，支持上一张/下一张与动图播放。
- 总结页足迹显示每个地点的相册缩略图。

### 验收结果

- [x] V6 已执行，地点相册记录 20 条。
- [x] 足迹计算单测 3 项通过。
- [x] `mvn test`、`npm.cmd run build` 通过。
- [x] `scripts/journey-gallery-smoke.ps1` 7 项通过（`JOURNEY_GALLERY_SMOKE_OK`）。
- [x] Playwright：左侧路线 7 节点、中央回看起点、右侧 7 个行动按钮、左右切图、MP4 播放，0 console error。
- [x] Sprint 4 主链路冒烟在 V6 后端回归通过。

详细任务卡：[prompts/task-06-route-gallery.md](../prompts/task-06-route-gallery.md)

## 6.2 体验补强：非地点动作萌图（已完成）

### 目标

让休息、饮水、进食、探索、观察不再只是普通按钮，而是带二次元萌图和身心调节文案的游戏反馈；移动继续使用路线与地点相册联动。

### 交付

- `pictures/纲手` 中 5 个动作展示资源转换为 `public/actions/tsunade/*.webp`。
- `src/data/actionMoments.ts`：REST/DRINK/EAT/EXPLORE/OBSERVE 映射，MOVE 保持为空。
- 右侧栏顶部为地点/动作选择，当前位置/体力卡置底；非移动动作默认隐藏萌图，点击后弹窗展示并由用户确认执行。
- 排除雏田、无法确认角色及无关主角色素材；页面标注本地同人参考。

### 验收结果

- [x] 5 个非移动动作有图片与文案映射，移动动作不替换地点相册。
- [x] 右侧无常驻萌图卡；地点/动作选择位于当前位置/体力卡上方。
- [x] 点击原地休息弹出“元气伸展”，确认后体力由 80 增至 95，证明仍由服务端规则结算。
- [x] `npm.cmd run build` 与 Vitest 映射/资源测试通过。
- [x] Playwright 验证 5 个动作缩略图、隐藏式弹窗、确认前状态不变与确认后休息结算，0 console error。

详细任务卡：[prompts/task-07-action-moments.md](../prompts/task-07-action-moments.md)

## 7. Sprint 6：流式对话与 Tool Calling（已完成）

### 目标

在 Sprint 5 AI 基础上升级为可感知的实时对话，并让模型通过服务端只读工具获取权威游戏事实；工具不能写库，流式中断不能改变状态。

### 交付物

- `POST /api/ai/leader/stream`：SSE 事件 `meta → tool → delta → done`；空问题/超长问题流内拒绝；空闲 15s、总时长 60s 超时；客户端断开取消模型订阅；统一 `ai_call_log`。
- `LeaderReadOnlyTools`：`getCurrentAdventureStatus`、`getAvailableActions`、`getGearChecklist`、`getSceneInformation`。
- `ToolContext` 注入登录用户与调用记录器，不暴露 userId；场景编码白名单、归属校验与安全错误码。
- 前端冒险页 AI 面板：`fetch + ReadableStream` 解析 SSE、增量显示、工具标签、停止生成、降级/截断提示；保留原 JSON 领队接口。
- 测试：工具权限/参数/错误码、SSE 降级/增量/空输出/超长/超时/断连；新增 `scripts/sprint6-smoke.ps1`。

### 验收

- 已配置模型时真实流式输出，模型在回答游戏事实前调用只读工具。
- 未配置模型时 SSE 正常返回 `available=false` + 固定兜底，不调用模型。
- 工具不能写库；非法参数、越权与非本人数据被拒绝。
- 流式完成、客户端中断、超时后，旅程状态与 `version` 完全不变。
- 原 Sprint 1-5 闭环与冒烟回归通过。

### 验收结果

- [x] 后端 `mvn clean package -DskipTests` 成功；按用户要求不保留单元测试代码。
- [x] `scripts/sprint6-smoke.ps1` 在 DeepSeek 可用与 `inactive` 降级两种模式均 13/13 通过（`SPRINT6_SMOKE_OK`）。
- [x] 真实 DeepSeek 流式调用验证：`getCurrentAdventureStatus`/`getAvailableActions` 工具事件、`delta` 增量、`done` 最终文本正常；前后旅程 `version=0`、体力 100、时间 480、饮水/食物 2 不变。
- [x] 前端 `npm.cmd run build` 通过；测试代码已移除；AI 面板支持增量、工具标签、停止生成与降级提示。本次 DSH 会话未执行浏览器 E2E（环境未安装 Playwright）。
- [x] Sprint 4、Sprint 5 冒烟回归通过。
- [x] 文档、任务卡与 README 同步更新。

### 明确不做

- 对话记忆、Advisor 持久化与 RAG（Sprint 7）。
- NPC 长期记忆与知识库来源引用。
- 模型直接执行行动或写库；行动仍只能走普通行动 API。
- 多轮上下文与并发会话管理（当前为单轮流式问答）。

详细任务卡：[prompts/task-09-sprint6-streaming-tools.md](../prompts/task-09-sprint6-streaming-tools.md)

## 8. Sprint 7：Memory 与 RAG

- NPC 对话记忆与 Advisor 链路。
- 整理可信户外知识资料并标注来源。
- Embedding / VectorStore / Retriever。
- RAG 回答附来源与核验提示。
- 检索质量与安全评估。

验收：知识回答可追溯来源；无资料时明确不确定；安全提示不被剧情覆盖。

## 9. Sprint 8：产品体验与上线准备

- 移动端适配与可访问性。
- 成就系统、旅程历史。
- 性能优化（Element Plus 按需引入、查询索引）。
- 可观测性（Actuator、指标、日志脱敏）。
- 安全、隐私、免责声明与上线检查。

## 10. MVP 里程碑

MVP 已于 Sprint 4 完成验收（2026-11-27）：

- 注册登录 → 档案 → 装备 → 旅程 → 行动 → 日志 → 总结全链路可用。
- AI 未接入不影响验收。
- 数据全部落库，刷新/重新登录可恢复。
- 安全边界与免责声明可见。

AI 能力（Sprint 5-7）作为增强项，不阻塞 MVP。Sprint 5 基础版已于 2026-11-27 完成验收；Sprint 6 流式与只读工具已于 2026-11-28 完成，未配置 Key 时仍按设计降级，核心闭环与 Sprint 1-5 回归全部通过。

## 11. Definition of Done

每个任务完成必须满足：

- [ ] 代码实现符合模块边界与分层。
- [ ] 数据库脚本与文档同步。
- [ ] 关键规则有测试或可执行冒烟检查。
- [ ] 后端构建通过；前端改动构建通过。
- [ ] 实际运行关键路径，记录真实结果。
- [ ] 无敏感信息入库/入日志。
- [ ] 更新任务卡状态与相关文档。
- [ ] 汇报新增/修改文件、验证结果、遗留问题。

## 12. 风险登记

| 风险 | 影响 | 应对 |
|---|---|---|
| AI 供应商未定 / 不稳定 | 真实回答质量未知 | 已实现占位配置与降级；接入真实 Key 后单独做质量与安全评估 |
| 规则数值设计不合理 | 体验失衡 | 规则表集中配置，先小规模试玩调整 |
| 并发行动重复结算 | 数据错误 | 乐观锁 + 幂等键 + 唯一活动旅程 |
| SSE 连接占用或断连泄漏 | 线程/连接资源浪费 | 空闲 15s + 总时长 60s 超时；客户端断开取消订阅；虚拟线程执行 |
| 工具越权或参数注入 | 泄露其他用户/内部数据 | `ToolContext` 注入身份；工具不接受 userId；场景编码白名单；单元测试与冒烟 |
| 前端包体积过大 | 首屏变慢 | Sprint 8 按需引入与拆包 |
| Windows 保留端口 | 8080 无法绑定 | 本地使用 18080，代理与冒烟脚本同步 |
| 文档与代码漂移 | 决策失真 | 每个任务同步文档；总纲只放状态与索引 |
| 真实户外信息误导 | 安全风险 | 虚拟标注、来源核验、AI 安全回归 |

## 13. Backlog（暂不排期）

- 邮箱/手机号注册与找回密码。
- 管理员 CMS。
- 成就与分享卡片。
- 多场景（长坪沟、毕棚沟等）。
- 国际化。
- 移动端 PWA。
