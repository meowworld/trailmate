# Task 03 — Sprint 3：冒险引擎（海子沟主线）

> 状态：已完成（2026-11-27）。

请先阅读 `AGENTS.md`、`docs/03-system-architecture.md`、`docs/05-database-design.md`、`docs/07-engineering-conventions.md`、`docs/08-safety-and-content-boundaries.md`、`docs/10-api-and-state-design.md` 第 4-6 节。

## 前置条件

- Sprint 2（装备与行前准备）已完成。
- 用户档案与必需装备检查可用。

## 任务目标

实现海子沟冒险闭环：创建旅程、执行行动、持久化状态与日志、暂停/继续、安全结束，并提供最小可用的冒险主界面。

## 明确的非目标

- 不做 AI 对话与 NPC（Sprint 4-6）。
- 不做多场景（首版只开放 `haizigou`）。
- 不做成就、分享、排行榜。
- 不做复杂战斗或随机大模型叙事。

## 技术约束

- 新增功能包 `trailmate-server/src/main/java/com/trailmate/adventure/`（单服务按目录划分，沿用 controller / service / mapper / dto / rule 结构）。
- 更新启动类 `@MapperScan` 增加 `com.trailmate.adventure.mapper`；不新增 Maven 模块。
- V3 脚本 `database/V3__adventure_engine.sql`，包含场景/地点/连接/实例/玩家状态/行动日志/物资，内含海子沟种子数据（5-8 个地点、1 条主线）。
- 规则数值集中在 Java 常量/配置类；前端只展示。
- 状态变更在事务内完成；`version` 乐观锁；`requestId` 幂等；`active_token` 唯一索引。
- 所有资源校验归属；非法状态迁移返回 409。
- 安全结束使用 ABORTED + 安全叙事，不使用惩罚性表达。

## 数据模型

按 `docs/05-database-design.md` 第 5 节：

- `adventure_scene`
- `adventure_location`
- `adventure_location_link`
- `adventure_instance`（含 `active_token`、`version`）
- `adventure_player_state`（energy/time/water/food/version）
- `adventure_action_log`（`UNIQUE(instance_id, request_id)`）
- `adventure_inventory`（可选，首版可只建表不写入）

## 后端 API

详细契约见 `docs/10-api-and-state-design.md`。

1. `GET /api/scenes`、`GET /api/scenes/{code}`（需登录）。
2. `POST /api/adventures`：开始旅程。
   - 校验档案完成、必需装备 ready、场景开放。
   - 已有活动实例时返回该实例（幂等），不重复创建。
   - 初始化起点、体力、时间、饮水/食物；考虑档案风格修正。
3. `GET /api/adventures/active`：无则 `data=null`。
4. `GET /api/adventures/{id}`：旅程视图。
5. `POST /api/adventures/{id}/actions`：执行行动。
   - `actionType`：MOVE/REST/DRINK/EAT/EXPLORE/OBSERVE。
   - 校验版本、状态、地点连接、资源下限。
   - 写日志 + 更新状态同事务。
   - 重复 `requestId` 返回首次结果，不重复结算。
6. `GET /api/adventures/{id}/logs?page&pageSize`（pageSize<=50）。
7. `POST /api/adventures/{id}/pause|resume|end`：
   - 状态机校验。
   - 结束释放 `active_token`，记录 `endedAt` 与 `endReason`。
8. 体力=0 或时间耗尽：自动 ABORTED，安全撤离叙事。

## 规则基线

- 初始：体力 100、时间 480 分钟、水 2、食物 2。
- MOVE：按连接扣时间/体力。
- REST：时间 -20，体力 +15（上限 100）。
- DRINK：水 -1，体力 +8，时间 -2；无水拒绝。
- EAT：食物 -1，体力 +15，时间 -15；无食物拒绝。
- EXPLORE：时间 -15，体力 -10，记录探索进度（每地点一次）。
- OBSERVE：时间 -5，体力 -2，返回静态叙事。
- 体能系数：LOW 1.2 / MEDIUM 1.0 / HIGH 0.85（移动体力消耗）。
- 风格：RELAXED 初始时间 +60；CHALLENGING 初始时间 -60。

数值可在实现时微调，但必须集中配置并同步文档。

## 前端

- 新增 `src/views/adventure/AdventureView.vue`，路由 `/adventure/:instanceId`，需登录。
- 新增 `src/api/adventure.ts`。
- 页面：
  - 场景叙事 + 当前地点。
  - 状态面板：体力条、剩余时间、水/食物。
  - 行动列表来自服务端 `availableActions`，不自行拼装。
  - 行动日志。
  - 暂停/继续/结束按钮，结束需二次确认。
  - 安全提示独立展示。
- 首页/准备页增加“开始旅程”入口；已有活动旅程时显示“继续旅程”。
- 行动提交使用服务端返回的 `version` 与随机 `requestId`；409 时提示刷新。

## 测试与验证

1. 单元测试：
   - 每种行动的边界（体力不足、水/食物为 0、时间耗尽）。
   - 状态机合法/非法迁移。
   - 体能/风格修正。
2. 新增 `scripts/sprint3-smoke.ps1`（带 BOM UTF-8）：
   - 未登录 401。
   - 准备完成后的账号开始旅程。
   - 重复开始返回同一实例。
   - 执行 MOVE/REST/DRINK，检查状态变化与日志。
   - 重复 requestId 不重复扣减。
   - 错误版本返回 409。
   - 暂停后行动失败；继续后可行动；结束后释放活动旅程。
   - 输出 `SPRINT3_SMOKE_OK`。
3. 构建与 E2E：
   - 后端 `mvn clean install`。
   - 前端 `npm.cmd run build`。
   - Playwright：开始旅程 → 行动 → 刷新恢复 → 暂停/继续 → 结束。

## 验收标准

- [x] 同一用户同一场景最多一个活动旅程。
- [x] 客户端不能提交最终体力/物资值。
- [x] 非法行动与非法状态迁移返回明确错误。
- [x] 每次行动一条日志，重复请求不重复结算。
- [x] 刷新/重新登录可恢复旅程。
- [x] 结束旅程后 `active_token` 释放，可开始新旅程。
- [x] 体力/时间耗尽触发安全结束。
- [x] 构建、测试、冒烟、E2E 实际通过并留证。
- [x] 文档同步更新。

## 最终汇报

- 新增/修改文件与模块。
- V3 脚本、种子地点与主线说明。
- 状态机与规则实现位置。
- 实际命令与真实结果（构建、测试、冒烟、E2E）。
- 已知限制与 Sprint 4 衔接点（任务、事件、总结）。

## 执行结果（2026-11-27）

- 交付：`com.trailmate.adventure` 全链路；所有 Controller 接口带注释描述；前端 `/adventure/:instanceId?` 与导航/首页/准备页入口。
- 关键实现位置：规则 `rule/AdventureRules`、状态机 `rule/AdventureStatus`、接口 `controller/AdventureController`、`controller/SceneController`、结算 `service/impl/AdventureServiceImpl`、视图装配 `service/support/AdventureViewAssembler`。
- 版本语义：仅行动递增 `version`（实例与玩家状态同步），pause/resume/end 使用状态 CAS；避免生命周期操作与客户端 `expectedVersion` 错位。
- 验证：规则单测 4 项（累计 7 项）通过；后端打包成功；`npm.cmd run build` 通过；`sprint3-smoke.ps1` 26 项全通过；Sprint 1/2 冒烟回归通过；Playwright 全流程 0 console error。
- 遗留：后端 API 集成测试（Spring Boot Test）仍待补；E2E 尚未落为脚本；Element Plus 全量引入（既有技术债）。
- Sprint 4 衔接：任务/事件/总结接入现有 `adventure_action_log` 与 `adventure_inventory`，保持 Java 权威与白名单配置。
