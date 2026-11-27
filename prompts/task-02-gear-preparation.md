# Task 02 — Sprint 2：装备与行前准备

> 状态：已完成（2026-11-27）。验收结果见 `docs/09-development-roadmap.md`。

请先阅读 `AGENTS.md`、`docs/02-product-requirements.md`、`docs/05-database-design.md`、`docs/07-engineering-conventions.md`、`docs/10-api-and-state-design.md`。

## 任务目标

实现“行前准备”闭环：用户可以查看海子沟装备清单、标记准备状态，并获得由 Java 规则计算的必需装备检查结果。前端新增 `/preparation` 页面。

## 明确的非目标

- 不做装备商城、库存数量、重量/负重计算。
- 不做旅程内物资消耗（Sprint 3）。
- 不接入 AI 装备顾问（Sprint 5）。
- 不修改用户系统、档案与现有接口语义。

## 技术约束

- 新增功能包 `trailmate-server/src/main/java/com/trailmate/gear/`（单服务按功能目录划分），依赖由根 `pom.xml` 统一管理。
- 启动类 `@MapperScan` 增加 `com.trailmate.gear.mapper`。
- 数据库使用新脚本 `database/V2__gear_and_preparation.sql`，不修改 V1，不使用 Flyway。
- 身份使用 `StpUtil.getLoginIdAsLong()`，不接收客户端 userId。
- 装备检查由 Java 规则计算，禁止调用 LLM。
- 新增依赖/模块后同步 `docs/04-technology-stack.md`、`docs/05-database-design.md`、`docs/09-development-roadmap.md`。

## 数据库（V2）

按 `docs/05-database-design.md` 第 4 节创建：

- `gear_item`：`id, code(unique), name, category, description, required_default, weight_grams, sort_order, status, create_time, update_time`。
- `hiker_gear`：`id, user_id, gear_item_id, prepared, note, create_time, update_time`，唯一索引 `(user_id, gear_item_id)`。
- 首批种子数据 8-12 项，至少 5 项必需，例如：hiking_boots、rain_jacket、warm_layer、headlamp、first_aid_kit、water_bottle、energy_food、trekking_poles、sun_protection。
- 脚本可重复执行（`CREATE TABLE IF NOT EXISTS`；种子使用 `INSERT ... ON DUPLICATE KEY UPDATE` 或先判断）。

## 后端 API

统一返回 `Result<T>`。详细契约见 `docs/10-api-and-state-design.md` 第 3 节。

1. `GET /api/gear/catalog`
   - 返回上架装备与当前用户 `prepared` 状态。
2. `GET /api/gear/checklist`
   - 返回 items + summary：`total, prepared, requiredTotal, requiredPrepared, requiredMissing, ready`。
   - `requiredMissing` 使用装备 code 列表。
3. `PUT /api/gear/checklist/{gearItemId}`
   - Body `{ "prepared": true }`。
   - 装备不存在/停用返回 404。
   - 首次写入创建 `hiker_gear` 行，之后更新；唯一索引兜底并发。
   - 返回更新后的单项或完整 checklist（二选一并在文档写明）。

## 规则

- `ready = requiredMissing.isEmpty()`。
- 必需装备由 `required_default=1 AND status=1` 决定。
- 停用装备不出现在目录与检查中。
- 所有查询按 `user_id` 隔离；不允许读写他人准备状态。

## 前端

- 新增 `src/views/preparation/PreparationView.vue`，路由 `/preparation`，`meta.requiresAuth`。
- 导航与首页 CTA：已登录用户从档案页/首页可进入行前准备。
- 页面内容：
  - 分类展示装备（FOOTWEAR/CLOTHING/SAFETY/FOOD/WATER/TOOL/OTHER 中文标签）。
  - 必需项标识；缺失时醒目提示。
  - 完成度进度；`ready` 时显示可继续提示（下一 Sprint 才接开始旅程）。
  - 开关/复选框更新准备状态，带 loading 与错误提示。
  - 安全声明：虚拟体验，不构成真实装备建议。
- 新增 `src/api/gear.ts`，类型与后端 DTO 对齐。

## 测试与验证

1. 后端单元测试：必需项汇总与缺失列表（纯规则类）。
2. 新增 `scripts/sprint2-smoke.ps1`（带 BOM UTF-8）：
   - 未登录访问 checklist 返回 401。
   - 注册随机账号并登录。
   - 获取清单，记录初始 `ready=false`（若种子必需项默认未准备）。
   - 更新一项准备状态，确认持久化。
   - 更新全部必需项后 `ready=true`。
   - 非法 gearItemId 返回 404。
   - 输出 `SPRINT2_SMOKE_OK`。
3. 构建：
   ```powershell
   $env:JAVA_HOME = 'D:\adevtool\jdk-21.0.12.1'
   cd trailmate-server
   mvn clean install
   cd ..\trailmate-web
   npm.cmd run build
   ```
4. Playwright 验证：登录 → 进入 `/preparation` → 勾选必需项 → 刷新后保留 → 完成度变化。

## 验收标准

- [x] 未登录访问装备 API 返回 401。
- [x] 目录与清单只展示当前用户状态。
- [x] 必需装备缺失时 `ready=false` 且缺失列表正确。
- [x] 重复更新不产生重复行，结果幂等。
- [x] 刷新页面后准备状态保留。
- [x] 后端构建、单元测试、前端构建、Sprint 2 冒烟全部实际通过。
- [x] 文档与数据库版本记录已更新。

## 最终汇报

- 新增/修改文件与模块。
- V2 脚本与种子数据说明。
- API 契约实现情况。
- 实际执行的命令与真实输出（构建、测试、冒烟、E2E）。
- 遗留问题与 Sprint 3 衔接点。
