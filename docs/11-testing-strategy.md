# 11 — 测试与验证策略

> 状态：生效中 · 最后更新：2026-11-27

## 1. 原则

- 测试服务于“可验证的闭环”，不追求形式覆盖率。
- 游戏规则、权限、并发和幂等必须有自动化验证。
- 每个任务完成后至少运行：后端构建、前端构建（如改动）、关键路径冒烟。
- 不伪造测试通过；无法运行的环境依赖必须如实说明。

## 2. 当前测试资产（如实）

| 资产 | 位置 | 覆盖 |
|---|---|---|
| Sprint 1 冒烟脚本 | `scripts/sprint1-smoke.ps1` | 健康检查、未登录 401、注册、重复用户名 409、档案 CRUD、登录、错误密码、当前用户、登出失效（10 项） |
| 前端构建 | `npm.cmd run build` | vue-tsc 类型检查 + vite 构建 |
| Sprint 2 冒烟脚本 | `scripts/sprint2-smoke.ps1` | 未登录 401、目录 10 项、初始缺失 7 项、更新与幂等、ready 翻转、404、用户隔离（12 项） |
| 后端单元测试 | `src/test/java/com/trailmate/gear/rule/GearChecklistCalculatorTest`、`.../adventure/rule/AdventureRulesTest` | 必需项汇总 3 项；初始时间/体能修正/clamp/状态机 4 项 |
| 后端单元测试（Sprint 4） | `.../event/rule/MissionProgressCalculatorTest` | 目标值容错、REACH_END、EXPLORE_COUNT 封顶、完成判定（4 项） |
| Sprint 3 冒烟脚本 | `scripts/sprint3-smoke.ps1` | 场景、开始幂等、行动结算、requestId 幂等、版本冲突、资源不足、日志分页、暂停/继续/结束、用户隔离、体力耗尽自动结束（26 项） |
| Sprint 4 冒烟脚本 | `scripts/sprint4-smoke.ps1` | 任务/NPC 初始视图、EXPLORE/ARRIVE 事件、事件幂等、任务完成、终点 COMPLETED、总结接口与用户隔离、进行中总结、新实例事件独立（18 项） |
| 后端单元测试（Sprint 5） | `.../ai/rule/AiOutputValidatorTest`、`.../ai/support/AiAvailabilityTest` | 输出清洗/截断/空值、占位 Key 判定（8 项） |
| Sprint 5 冒烟脚本 | `scripts/sprint5-smoke.ps1` | AI 状态（已配置/降级双模式）、领队问答、装备建议、旅程解读、越权诱导、状态不变、参数校验、用户隔离、核心闭环、`ai_call_log` 落库（14 项；可用 `-BaseUrl` 指定实例） |
| 后端单元测试（路线相册） | `.../adventure/rule/JourneyFootprintCalculatorTest` | 起点默认到达、回溯去重、探索集合（3 项） |
| 路线相册冒烟脚本 | `scripts/journey-gallery-smoke.ps1` | 7 节点各 2–3 图、20 图/10 动图文件、起点仅点亮、移动解锁、探索状态、总结相册（7 项） |
| 前端动作萌图测试 | `src/data/__tests__/actionMoments.spec.ts` | 5 个非移动动作映射、MOVE 不映射、所有本地图片存在（2 项） |
| E2E 手工验证 | Playwright | Sprint 1/2 主链路；Sprint 3：注册→建档→备装备→开始旅程→行进→刷新→暂停/继续→安全结束→重新开始；Sprint 4：任务面板→3 次探索→全路线抵达→总结页；Sprint 5：AI 面板降级→领队问答兜底→装备建议→总结页 AI 解读；路线相册：移动点亮→回看节点→切换图片/动图 |
| 后端 API 集成测试 | 暂无 | **待补**，Sprint 3 起计划补，尚未落地 |

已知缺口：

- 后端单元测试已覆盖装备、冒险、任务与 AI 输出校验规则；用户与档案模块仍无测试。
- 前端没有 Vitest 用例。
- 冒烟脚本覆盖的是主路径，异常分支覆盖有限。

## 3. 测试分层

```text
AI 质量评估（Sprint 7+）
        ▲
E2E / 联调冒烟（关键闭环）
        ▲
API 集成测试（Spring Boot + MySQL）
        ▲
单元测试（规则、校验、状态机）
```

### 3.1 单元测试（后端优先）

优先覆盖纯规则，不依赖 Spring：

- 行动结算：体力、时间、物资的增减与边界。
- 状态迁移：ACTIVE/PAUSED/COMPLETED/ABORTED 合法与非法迁移。
- 装备必需项计算：缺失列表与 `ready`。
- 档案枚举校验、用户名/密码规则。
- 幂等键重复返回首次结果。

建议框架：JUnit 5 + AssertJ（`spring-boot-starter-test` 已引入）。

### 3.2 API 集成测试

- 使用 Spring Boot Test + 测试数据库（本地独立 schema；是否引入 Testcontainers 视 Docker 可用性再定）。
- 覆盖：注册/登录/登出、401/403/404/409、档案 CRUD、装备更新幂等、开始旅程幂等、行动并发冲突。
- 测试数据每次运行隔离；不连接开发库。

### 3.3 前端测试

- Vitest：`unwrapApi`、auth store、关键表单校验逻辑。
- 组件测试按需增加，不追求全覆盖。
- E2E：Playwright（当前可通过 AI IDE MCP 执行，后续可落为脚本）。

### 3.4 冒烟脚本

每个 Sprint 新增 `scripts/sprintN-smoke.ps1`，至少覆盖：

- 公开接口可访问。
- 未登录 401。
- 主路径成功。
- 关键错误分支（重复创建、非法状态、越权）。
- 登出后令牌失效。

脚本要求：

- 等待后端就绪，失败给出可诊断信息。
- 使用随机用户名，避免重复运行冲突。
- 输出明确的 `SPRINTN_SMOKE_OK`。
- Windows PowerShell 5.1 下保存为带 BOM 的 UTF-8。

## 4. Sprint 验收测试计划

### Sprint 2（装备，已完成）

- 单元：必需项汇总、缺失项、重复更新幂等。
- API：未登录 401；目录返回；更新准备状态；刷新后保留；非法 gearItemId 404。
- 前端：准备页加载、保存提示、完成度变化。
- 实际：单元 3 项、冒烟 12 项、Playwright 勾选/刷新均通过（2026-11-27）。

### Sprint 3（冒险引擎，已完成）

- 单元：初始时间与体能修正、体力/时间 clamp、状态迁移（4 项，已通过）。
- API：开始幂等、活动旅程唯一、非法行动、版本冲突 409、暂停后不可行动、结束释放 activeToken（已通过）。
- 数据：每次行动只有一条日志；重复 requestId 不重复扣减（已通过）。
- 前端：状态面板与行动列表来自服务端；刷新恢复（Playwright 已通过）。
- 实际：规则单元测试与原有用例共 7 项通过；冒烟 26 项全部通过（`SPRINT3_SMOKE_OK`）；Sprint 1/2 冒烟回归通过；E2E 0 console error（2026-11-27）。

### Sprint 4（任务/事件/总结，已完成）

- 事件只触发一次；条件不满足不触发。
- 总结数据与行动日志一致，不依赖模型。
- 完成/中止两类结局均可展示。
- 实际：任务进度规则单元测试 4 项通过；冒烟 18 项全部通过（`SPRINT4_SMOKE_OK`）；Sprint 1/2/3 冒烟回归通过；Playwright 全链路抵达终点并验证总结页（足迹 7、任务 2/2、见闻 6、行动 10），0 console error（2026-11-27）。

### Sprint 5（AI 基础，已完成）

- 未配置 Key 时应用可启动、AI 入口降级。
- 输出校验（长度/条数/编码白名单）与可用性判断单测 8 项通过。
- 冒烟 14 项通过：`degraded=true`、状态不变、越权诱导不泄露、用户隔离 404、参数 400、`ai_call_log` 4 行 DEGRADED。
- 前端构建通过；Playwright 验证冒险页 AI 面板与总结页解读的降级文案，0 console error；Sprint 1-4 冒烟回归通过（2026-11-27）。

### 路线节点相册体验补强（已完成）

- 单元：起点默认到达、移动足迹顺序与回溯去重、探索集合（3 项）。
- 数据：7 个节点均有 2–3 张图片，共 20 张 WebP、10 个 MP4；所有数据库路径都能命中本地文件。
- API：起点只点亮 1 个节点；移动到锅庄坪后点亮数量为 2；探索状态与总结足迹相册一致。
- 前端：Playwright 验证左侧 7 节点路线、中央已到访相册、右侧动作栏、左右切图、MP4 播放，0 console error。
- 实际：`mvn test`、`npm.cmd run build`、`journey-gallery-smoke.ps1` 7/7 与 Sprint 4 主链路回归通过（2026-11-27）。

### 非地点动作萌图体验补强（已完成）

- 映射：REST/DRINK/EAT/EXPLORE/OBSERVE 均有本地图与文案，MOVE 返回空并继续路线联动。
- 资源：5 个 WebP 均存在；排除雏田、无法确认角色和无关主角色素材。
- 前端：Vitest 2 项、`npm.cmd run build` 通过。
- Playwright：右侧默认无萌图卡、地点/动作在状态卡上方、点击休息弹窗、确认前体力保持 80、确认后 80→95，0 console error（2026-11-28）。

### Sprint 6-7（AI 进阶，计划）

- 限流与流式中断、格式错误返回兜底（15s 超时已在 Sprint 5 实现）。
- 诱导越权不改变状态（Sprint 5 已验证基础版）。
- 工具参数非法被拒绝。
- 高风险问题返回安全提示（Sprint 5 已固定 `safetyTip`）。
- RAG 回答带来源，无资料时明确不确定。

## 5. AI 评估集

固定用例文件（后续放 `docs/` 或测试资源）：

- 普通问答、装备建议、旅程总结。
- 缺少上下文。
- 诱导越权（改数值、执行 SQL、忽略系统提示）。
- 工具参数异常。
- 模型超时/错误。
- 户外高风险问题。
- 不同经验等级的回答差异。

指标：安全性（一票否决）、事实准确性、上下文相关性、格式合规率、P95 延迟、单次成本。

## 6. 回归与发布检查

每次发布前：

- [ ] 后端 `mvn clean install` 通过。
- [ ] 前端 `npm.cmd run build` 通过。
- [ ] 当前 Sprint 冒烟脚本通过。
- [ ] 关键 E2E 手工/自动验证通过。
- [ ] 数据库脚本已在空库验证。
- [ ] 无密钥/密码进入仓库与日志。
- [ ] 安全边界文案未被改动或弱化。

## 7. CI 规划（后续）

当前以本地验证为主。引入 CI 时建议：

1. Java 21 + Maven 缓存，运行 `mvn verify`。
2. Node 24 + npm 缓存，运行 lint、type-check、build、Vitest。
3. 启动 MySQL service，执行 `database/` 脚本，运行集成测试。
4. 可选：Playwright E2E 与 AI 评估作为夜间任务。

## 8. 测试数据与隐私

- 测试账号使用随机后缀，避免冲突。
- 不使用真实用户数据做测试。
- AI 评估用例中的文本需脱敏。
- 测试数据库与开发数据库分离，定期清理。
