# Task 04 — Sprint 4：任务、事件与 NPC（海子沟主线收束）

请先阅读 `AGENTS.md`、`docs/03-system-architecture.md`、`docs/05-database-design.md`、`docs/08-safety-and-content-boundaries.md`、`docs/10-api-and-state-design.md`、`docs/11-testing-strategy.md`。

## 前置条件

- Sprint 3（冒险引擎）已完成：旅程实例、行动结算、日志、暂停/继续/结束可用。

## 任务目标

在现有冒险闭环上补齐 Sprint 4 最小闭环：主线任务进度、地点一次性事件、静态 NPC 资料、旅程总结接口与总结页。

## 明确的非目标

- 不做 AI 对话、动态叙事生成（Sprint 5-6）。
- 不做多场景、成就、排行榜、分享。
- 不做可执行脚本的事件 DSL；事件条件首版为结构化字段（地点 + 触发类型）。

## 业务规则

- 主线任务来自数据库配置，首版类型：
  - `REACH_END`：抵达终点，进度 0/1。
  - `EXPLORE_COUNT`：完成 N 个不同地点的探索，进度封顶 N。
- 事件首版只支持两种触发：`ARRIVE`（移动到达地点时）与 `EXPLORE`（探索当前地点时）。
- 事件对同一旅程实例最多触发一次（`UNIQUE(instance_id, event_id)` 兜底），重复触发不重复记账、不重复叙事。
- 事件叙事追加为行动摘要中的提示，完整内容通过视图 `latestEvents` 与总结接口展示。
- NPC 为静态资料，按当前地点展示；不提供真实路线或安全承诺。
- 总结接口 `GET /api/adventures/{id}/summary`：仅本人可访问；数据全部可追溯到实例、玩家状态与行动日志。
- 旅程进行中也可查看总结（标记进行中）；全部任务完成不强制结束旅程，终点到达仍由行动结算决定。

## 技术约束

- 新增 V4 脚本 `database/V4__mission_event_npc.sql`：`adventure_mission`、`adventure_event`、`adventure_event_record`、`npc_profile` + 海子沟种子，可重复执行。
- 新增功能包 `com.trailmate.event`（entity / mapper / dto / rule / service），不新增 Maven 模块。
- `@MapperScan` 增加 `com.trailmate.event.mapper`；adventure → event 单向依赖，event 不依赖 adventure。
- 规则计算集中在 Java（`MissionProgressCalculator`），前端只展示。
- 事件触发在行动事务内完成；事件记录只追加。
- 安全措辞沿用 `docs/08`：不渲染失败羞辱，不把游戏数值表述为真实状态。

## 实施步骤

1. 创建 V4 SQL 并执行，验证幂等与中文编码。
2. 实现 event 包：实体、Mapper、任务进度计算、事件触发、NPC 查询、DTO。
3. 扩展冒险视图（missions / currentNpcs / latestEvents）与行动结算接入事件触发。
4. 新增总结接口与响应 DTO（足迹、任务、事件、行动统计、结局叙事）。
5. 单元测试任务进度计算；新增 `scripts/sprint4-smoke.ps1`。
6. 前端：冒险页任务/NPC/事件展示，新增 `/journey/:instanceId/summary` 总结页与入口。
7. 构建、冒烟、Playwright E2E 与 Sprint 1-3 回归。
8. 同步文档、任务卡与路线图。

## 验收标准

- [x] V4 可重复执行，种子含 2 条主线任务、地点事件与 NPC。
- [x] 旅程视图返回任务进度、当前地点 NPC、最近事件。
- [x] EXPLORE / MOVE 按规则触发事件，且同实例事件只记录一次。
- [x] 抵达终点旅程 COMPLETED，总结接口返回完整足迹、任务完成与事件列表。
- [x] 进行中的旅程可查看总结，非本人访问返回 404。
- [x] 任务进度计算有单元测试；冒烟覆盖事件幂等与总结。
- [x] 前端构建通过，E2E 覆盖任务面板与总结页，0 console error。
- [x] Sprint 1-3 冒烟回归通过；文档同步。

## 最终汇报

- 新增/修改文件与模块。
- V4 表、种子与事件/任务设计说明。
- 实际命令与真实结果（构建、测试、冒烟、E2E）。
- 已知限制与 Sprint 5 衔接点。
