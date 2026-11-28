# TrailMate 项目总纲

> 本文件是项目的入口与状态页：只保留产品定位、关键决策、当前进度、路线与红线。
> 详细规范在 `docs/`，可执行任务在 `prompts/`。最后更新：2026-11-28。

## 1. 文档地图

| 文件 | 作用 |
|---|---|
| [README.md](README.md) | 快速启动、目录结构、环境变量 |
| [AGENTS.md](AGENTS.md) | AI IDE 工作约定与不可违背原则 |
| [docs/01-project-overview.md](docs/01-project-overview.md) | 产品定位、体验循环、成功标准 |
| [docs/02-product-requirements.md](docs/02-product-requirements.md) | PRD、用户故事、MVP 验收 |
| [docs/03-system-architecture.md](docs/03-system-architecture.md) | 架构、模块边界、状态机、并发 |
| [docs/04-technology-stack.md](docs/04-technology-stack.md) | 实际版本基线与环境注意事项 |
| [docs/05-database-design.md](docs/05-database-design.md) | 当前表结构与 V1-V6 变更 |
| [docs/06-spring-ai-design.md](docs/06-spring-ai-design.md) | AI 边界、上下文契约、工具白名单 |
| [docs/07-engineering-conventions.md](docs/07-engineering-conventions.md) | 分层、API、安全、前端规范 |
| [docs/08-safety-and-content-boundaries.md](docs/08-safety-and-content-boundaries.md) | 户外安全与内容边界 |
| [docs/09-development-roadmap.md](docs/09-development-roadmap.md) | Sprint 计划、DoD、风险登记 |
| [docs/10-api-and-state-design.md](docs/10-api-and-state-design.md) | 现有/计划 API 与行动规则 |
| [docs/11-testing-strategy.md](docs/11-testing-strategy.md) | 测试分层与验收计划 |
| [docs/12-route-gallery-assets.md](docs/12-route-gallery-assets.md) | 路线相册素材、标注与转换约定 |
| [docs/13-action-moments.md](docs/13-action-moments.md) | 非地点动作萌图、映射与素材边界 |
| [docs/14-deepseek-harness-handoff.md](docs/14-deepseek-harness-handoff.md) | DeepSeek Harness 迁移交接 |
| [prompts/README.md](prompts/README.md) | 任务卡索引与执行方式 |

## 2. 产品与 MVP

**山野同行 TrailMate**：面向普通用户的沉浸式徒步冒险 Web 应用。第一版以四姑娘山海子沟为核心场景，用户建立徒步者档案、准备装备、进入冒险、探索地点、完成任务、与 NPC/AI 领队互动并保存旅程。

MVP 闭环：

```text
注册登录 → 徒步者档案 → 装备准备 → 创建旅程 → 执行行动 → 保存记录 → 旅程总结
```

产品不是景区介绍页，也不是只有聊天框的 AI 问答；核心是“在规则世界中做选择，并看到可解释的后果”。

## 3. 已确认的关键决策

| 决策 | 结论 | 理由 |
|---|---|---|
| 认证方案 | SaToken 1.46.0，`Authorization: Bearer` | 与 Spring Boot 4 兼容，接入简单；替代资源包中的 JWT 方案 |
| 密码哈希 | BCrypt（`spring-security-crypto`） | 不引入完整 Spring Security 过滤链 |
| 数据库迁移 | `database/` 手动版本化 SQL，不使用 Flyway | 用户明确要求移除 Flyway；本地单库场景足够 |
| 架构 | 单服务 + 按功能分包，统一启动类装配 | 降低构建与运维复杂度，用包目录保持功能边界 |
| ORM | MyBatis-Plus 3.5.18 Boot 4 Starter | 与 Boot 4 匹配 |
| 游戏权威 | Java 规则与 MySQL 存档 | LLM 不写状态、不执行 SQL |
| AI 接入 | Spring AI 2.1.0，Sprint 5 已完成基础接入与降级 | 核心闭环稳定后再引入，避免阻塞 |
| 前端 | Vue 3.5 / Router 5 / Pinia 4 / Element Plus | 以实际脚手架版本为准 |
| 时间策略 | `Asia/Shanghai`，数据库 `DATETIME` | 单地域产品，保持简单一致 |
| 文档结构 | 根总纲 + `docs/` + `prompts/` | 避免单文件膨胀，任务可执行 |

## 4. 当前进度（2026-11-27）

### Sprint 0：环境准备 — 已完成

- JDK 21（21.0.12.1）、Maven 3.9.16、Node 24.19 / npm 11.17、MySQL 8.4.7。
- 本机 Windows 保留 TCP 端口 8071-8270，后端本地端口调整为 18080。

### Sprint 1：基础工程与用户系统 — 已完成

- 后端工程（当时为多模块，后续已合并为单服务）：`common`、`system`、`hiker`、`admin`。
- MySQL V1 建表：`sys_user`、`hiker_profile`、`sys_login_log`。
- SaToken 注册、登录、登出、当前用户；登录日志；BCrypt。
- 徒步者档案查询、创建、更新；受控枚举。
- 前端首页、登录、注册、档案页；路由守卫；账户区。
- 健康检查、Swagger UI 可访问。
- 验证证据：
  - 后端构建 `BUILD SUCCESS`。
  - 前端 `npm.cmd run build` 通过（仅 chunk 体积警告）。
  - `scripts/sprint1-smoke.ps1` 10 项全部通过（`SPRINT1_SMOKE_OK`）。
  - Playwright 端到端：注册 → 建档 → 刷新恢复 → 登出 → 守卫 → 登录回跳，0 console error。

### Sprint 2：装备与行前准备 — 已完成

- gear 功能包（`com.trailmate.gear`）：catalog / checklist / 更新准备状态。
- MySQL V2：`gear_item`、`hiker_gear`；10 项种子装备，7 项必需。
- 规则：`ready = 必需项无缺失`，由 Java 计算，不调用 LLM；唯一索引保证重复更新幂等。
- 前端 `/preparation`：分类清单、必需标识、缺失提示、完成度、保存反馈。
- 验证证据：
  - 后端 `mvn clean install` 通过，单元测试 3 项通过。
  - 前端 `npm.cmd run build` 通过（仅 chunk 体积警告）。
  - `scripts/sprint2-smoke.ps1` 12 项全部通过（`SPRINT2_SMOKE_OK`）。
  - Playwright：注册 → `/preparation` → 勾选必需项 → 刷新保留，0 console error。

### Sprint 3：冒险引擎 — 已完成

- adventure 功能包（`com.trailmate.adventure`）：场景、开始旅程、行动、日志、暂停/继续/结束。
- MySQL V3：7 张表 + 海子沟种子（1 场景、7 地点、12 条单向连接）。
- 规则引擎：初始体力 100、时间按风格 540/480/420；体能修正、clamp、状态机；行动结算由服务端完成。
- 并发与幂等：`active_token` 唯一、`(instance_id, request_id)` 唯一、`version` 乐观锁；生命周期切换用状态 CAS。
- 前端 `/adventure/:instanceId?`：叙事、状态面板、服务端行动列表、日志、暂停/继续/安全结束；导航/首页/准备页入口。
- 验证证据：
  - 规则单元测试 4 项（共 7 项）通过，后端打包成功。
  - 前端 `npm.cmd run build` 通过（仅 chunk 体积警告）。
  - `scripts/sprint3-smoke.ps1` 26 项全部通过（`SPRINT3_SMOKE_OK`）；Sprint 1/2 冒烟回归通过。
  - Playwright：注册 → 建档 → 备齐装备 → 开始旅程 → 行进 → 刷新恢复 → 暂停/继续 → 安全结束 → 重新开始，0 console error。

### Sprint 4：任务、事件与 NPC — 已完成

- event 功能包（`com.trailmate.event`）：任务进度、地点事件、NPC 静态资料、旅程总结。
- MySQL V4：`adventure_mission`、`adventure_event`、`adventure_event_record`、`npc_profile` + 海子沟种子（2 任务、10 事件、3 NPC）。
- 规则：MOVE 触发 ARRIVE、EXPLORE 触发地点事件；`UNIQUE(instance_id, event_id)` 保证每实例只触发一次；进度由 `MissionProgressCalculator` 计算。
- API：`GET /api/adventures/{id}/summary` 旅程总结（足迹、任务、事件、行动统计、结局叙事）。
- 前端：冒险页任务面板/此地人物/最近见闻；新增 `/journey/:instanceId/summary` 总结页。
- 验证证据：
  - 任务进度规则单元测试 4 项通过，后端打包成功。
  - 前端 `npm.cmd run build` 通过（仅 chunk 体积警告）。
  - `scripts/sprint4-smoke.ps1` 18 项全部通过（`SPRINT4_SMOKE_OK`）；Sprint 1/2/3 冒烟回归通过。
  - Playwright：注册 → 建档 → 备装备 → 3 次探索 → 全路线抵达犀牛海 → 总结页（足迹 7、任务 2/2、见闻 6、行动 10），0 console error。

### Sprint 5：Spring AI 基础接入 — 已完成

- Spring AI 2.1.0 BOM + `spring-ai-starter-model-openai`；默认 DeepSeek Chat（`deepseek-chat`），支持环境变量覆盖；Key 为空/占位时降级启动。
- ai 功能包（`com.trailmate.ai`）：状态、领队问答、装备建议、旅程解读；只读上下文，不写游戏状态。
- MySQL V5：`ai_call_log`（调用元数据脱敏日志，含降级/失败）。
- 降级：无 Key、超时（15s）、异常、空输出统一 `degraded=true` + 固定安全文案；装备编码白名单校验。
- 前端：冒险页 AI 领队面板、总结页 AI 解读按钮与降级提示。
- 验证证据：
  - 将 `AI_API_KEY` 置为占位或空时应用 8.2s 启动成功，无 Spring AI 报错。
  - 单元测试 8 项（共 19 项）通过，后端打包成功。
  - `scripts/sprint5-smoke.ps1` 14 项全部通过（`SPRINT5_SMOKE_OK`），含状态不变、越权诱导、用户隔离与 `ai_call_log` 落库。
  - 前端 `npm.cmd run build` 通过；Playwright 验证降级 UI，0 console error；Sprint 1-4 冒烟回归通过。
  - 切换 DeepSeek Chat 后复测：AI 状态可用，冒烟在已配置/降级两种模式下均 14/14，`ai_call_log` 4 行 `SUCCESS`。

### Sprint 6：流式对话与 Tool Calling — 已完成（2026-11-28）

- `POST /api/ai/leader/stream` SSE 输出 `meta/tool/delta/done`，支持增量显示、停止生成、空闲 15s / 总时长 60s 超时与断连取消。
- 四个只读工具：当前旅程状态、可用行动、装备清单、场景信息；`ToolContext` 注入登录用户，模型无法指定 userId，工具不写库。
- 空问题/超长问题在流内拒绝；非法场景编码、越权与查询异常返回安全错误码；`ai_call_log` 记录 `LEADER_CHAT`。
- 前端 AI 面板增量显示、工具标签、停止生成、降级/截断提示；原 JSON 领队接口保留。
- 验证证据：后端构建与 `scripts/sprint6-smoke.ps1` 在可用/降级两种模式 13/13 通过；真实 DeepSeek 调用触发工具且呼叫前后旅程状态不变；按用户要求不保留单元测试代码。

### 产品体验补强：路线相册 — 已完成（2026-11-27）

- V6 `adventure_location_photo`；海子沟 7 个节点共 20 张本地参考图，其中 10 张带 MP4 动图。
- `routeNodes` 由服务端根据实例当前地点与行动日志计算 `visited/current/explored`，到达节点后自动点亮。
- 冒险页新增左侧路线、中央相册、右侧状态与行动三栏联动，支持左右切图和动图；总结页足迹带缩略图，图片统一标注为本地游戏意境参考。
- 足迹计算单测 3 项、路线相册冒烟 7 项通过；Playwright 验证节点移动、回看相册与动图，0 console error。

### 产品体验补强：身心调节动作萌图 — 已完成（2026-11-28）

- 右侧动作栏将地点/动作选择置顶、当前位置与体力置底；REST/DRINK/EAT/EXPLORE/OBSERVE 点击后弹窗展示纲手萌图卡。
- 弹窗确认后仍由 Java 结算体力、时间与物资；图片不参与规则，MOVE 继续只联动路线和地点相册。
- 排除雏田、无法确认角色及带无关主角色的素材，页面标注本地同人参考。
- 前端构建、Vitest 映射/资源测试与 Playwright 悬停、休息结算验证通过。

### 下一步

执行 Sprint 7：Memory 与 RAG。路线见 [docs/09-development-roadmap.md](docs/09-development-roadmap.md)。

### 开发环境迁移：DeepSeek Harness — 已完成（2026-11-28）

- 现有仓库直接登记为 DSH workspace，不复制代码。
- 交接会话 `session-66fdf788-d3be-4aee-9a98-34a2506b56f1` 已只读确认架构、功能、V1–V6、素材边界与 Sprint 6 下一步。
- 密码、API Key、DSH 凭据和原始 `pictures/` 未进入提交。

## 5. 架构快照

```text
Vue 3 Web
   │ /api（Vite 代理）
   ▼
trailmate-server（单服务）
   ├── system    用户、认证、登录日志、健康检查
   ├── hiker     徒步者档案
   ├── gear      装备与行前准备        [已完成]
   ├── adventure 旅程、行动、状态机    [已完成]
   ├── event     任务、事件、NPC 静态资料 [已完成]
   └── ai        AI 状态、流式领队、只读工具、建议与降级 [已完成]
   │
   └── MyBatis-Plus → MySQL 8
```

功能包通过 Service 接口协作，公共能力收敛在 `common`；身份从 SaToken 获取，不信任客户端 userId。

## 6. 路线图

| Sprint | 主题 | 核心交付 | 状态 |
|---|---|---|---|
| 0 | 环境 | JDK/Maven/Node/MySQL | 已完成 |
| 1 | 用户系统 | 后端工程、SaToken、档案、Vue 页面 | 已完成 |
| 2 | 装备 | 装备字典、准备状态、必需项校验、准备页 | 已完成 |
| 3 | 冒险引擎 | 场景/地点、旅程、行动结算、暂停/结束 | 已完成 |
| 4 | 任务与事件 | 主线、事件、NPC 静态资料、旅程总结 | 已完成 |
| 5 | AI 基础 | ChatClient、领队、结构化输出、降级 | 已完成 |
| 体验补强 | 路线相册 | V6 地点图片、路线地图、到达点亮、动图 | 已完成 |
| 体验补强 | 动作萌图 | 非地点动作卡、萌图缩略图、身心调节文案 | 已完成 |
| 6 | 流式与工具 | SSE、只读 Tool Calling、超时与断连 | 已完成 |
| 7 | Memory 与 RAG | 对话记忆、知识库检索 | 下一步 |
| 8 | 体验与上线 | 移动端、成就、性能、安全 | 计划 |

MVP 已于 Sprint 4 完成验收（2026-11-27）；Sprint 5-6 AI 基础与流式工具已完成，AI 是增强项，不阻塞 MVP。

## 7. 红线

1. Java 是游戏状态、规则结算、存档与安全校验的唯一权威。
2. 模型不能直接修改体力、位置、物资、任务状态或数据库。
3. 确定性操作（喝水、休息、移动结算、装备检查）不调用模型。
4. 游戏存档必须落 MySQL；Chat Memory 仅用于对话连续性。
5. 不信任客户端 userId 与最终数值。
6. 真实户外安全优先，禁止鼓励封闭区域、违规穿越或淡化风险。
7. 不提交密码、令牌、API Key；日志与响应同样脱敏。
8. 不提前引入微服务、Kafka、Redis 集群、向量数据库等未被需要的组件。
9. 已执行数据库脚本不可修改；变更走新版本。
10. 构建/测试结果必须真实；不伪造通过。

## 8. 风险与技术债

| 项 | 影响 | 处理 |
|---|---|---|
| 后端缺 API 集成测试 | 回归风险 | 已有规则单测与冒烟；集成测试仍待补 |
| Element Plus 全量引入（~1.08MB chunk） | 首屏性能 | Sprint 8 按需引入/拆包 |
| 令牌存 `localStorage` | XSS 风险 | 不渲染未过滤 HTML；后续评估 HttpOnly Cookie |
| AI 供应商未定 | 真实回答质量未知 | 占位配置与降级已实现；接入真实 Key 后单独评估质量与安全 |
| Windows 保留 8071-8270 端口 | 8080 无法绑定 | 本地后端使用 18080，代理与冒烟脚本同步 |
| 规则数值未试玩 | 体验失衡 | 规则集中配置，小规模试玩后调整 |
| 档案 `preferences` 未暴露 | 功能缺口 | 有明确需求再设计接口 |

## 9. 与 AI 资源包（GPT 文档）的对齐结果

已吸收：

- 产品定位、核心体验循环、非目标与安全边界。
- PRD、用户故事、页面结构、MVP 范围。
- 单服务按功能分包架构、依赖方向、AI 与 Java 的职责边界。
- 数据库规划、Spring AI 学习路线、工程规范、Sprint 节奏、任务模板。

按项目实际调整：

- JWT → SaToken；完整 Spring Security → `spring-security-crypto`。
- Flyway → `database/` 手动版本化 SQL。
- Maven 3.9.x → 本机 3.6.3（已验证）；Node 22 → 24；Vue Router 4 → 5；Pinia 2/3 → 4。
- 数据库体能枚举 `NORMAL` → `MEDIUM`，与 Java 实现一致。
- 工程版本 `1.0.0-SNAPSHOT` → 实际 `0.1.0-SNAPSHOT`。
- 单文件总纲 → 根总纲 + `docs/01-11` + `prompts/`，新增 API/状态设计与测试策略。

## 10. 维护规则

- 每个任务完成后：更新对应文档、任务卡状态与本文进度。
- 新增依赖/模块/API/表结构/枚举：同一任务内更新 `docs/04`、`docs/05`、`docs/10`。
- 文档与代码冲突：以实际验证过的代码与构建结果为准，并立即修正文档。
- 本文不超过约 250 行；细节一律放入 `docs/`。
