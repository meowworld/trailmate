# 14 — DeepSeek Harness 迁移交接

> 状态：生效中 · 最后更新：2026-11-28

## 1. 迁移目标

将 TrailMate 后续开发切换到本机 DeepSeek Harness，并保留当前代码、约束、已完成功能、验证结果和关键设计决策。

- 代码工作区：`D:\workspace\java\trailmate`
- DSH 工作区：直接把上述现有目录登记为 workspace，不复制仓库。
- DSH CLI：`@deepseek-ai/dsh 0.2.1-rc.2`
- 基准提交：`0ab3be6`（路线相册、三栏冒险页与动作萌图）
- DSH workspace ID：`6408bae8-982e-4491-a9f1-c75bed722fb5`
- 首次交接会话：`session-66fdf788-d3be-4aee-9a98-34a2506b56f1`
- 会话标题：`TrailMate 迁移交接确认`

启动 DSH Web：

```powershell
cd D:\workspace\java\trailmate
dsh.cmd web --no-open --port 18082
```

首次启动打印的带 token URL 属于本地访问凭据，只用于当前浏览器会话，不写入文档或提交。

## 2. 新会话必读

按顺序阅读：

1. `AGENTS.md`
2. `README.md`
3. `TrailMate_Project_Plan.md`
4. `docs/01-project-overview.md`
5. `docs/02-product-requirements.md`
6. `docs/03-system-architecture.md`
7. `docs/04-technology-stack.md`
8. `docs/07-engineering-conventions.md`
9. `docs/08-safety-and-content-boundaries.md`
10. `docs/09-development-roadmap.md`

按任务继续读取：

- API/状态：`docs/10-api-and-state-design.md`
- 数据库：`docs/05-database-design.md`
- 路线素材：`docs/12-route-gallery-assets.md`
- 动作萌图：`docs/13-action-moments.md`

## 3. 当前产品状态

- Sprint 0–6 已完成。
- 冒险核心闭环、任务/事件/NPC、旅程总结、Spring AI 基础降级均已实现。
- 海子沟路线相册已完成：V6 地点图片表、7 节点 20 张 WebP、10 个 MP4、到达点亮、总结页缩略图。
- 冒险页采用三栏：左侧路线、中央地点相册、右侧下一步选择。
- 右侧地点移动在上，身心动作在下，当前位置和资源状态卡在底部。
- 非移动动作默认隐藏萌图；点击后弹窗，确认执行才调用动作接口。
- 当前 Sprint 6（流式对话与只读 Tool Calling）已完成；下一步产品开发为 Sprint 7：Memory 与 RAG。

## 4. 架构与不可变边界

- 单服务 Spring Boot 4.2，按功能包组织，不拆微服务。
- Java 是行动规则、体力、时间、物资、位置、任务和事件状态的唯一权威。
- 前端只提交行动意图、`requestId` 与 `expectedVersion`。
- LLM 不得直接修改数据库或游戏状态；AI Tool 必须经过服务端权限、参数和业务规则校验。
- 用户档案、旅程、行动日志、事件、地点相册元数据落 MySQL。
- 真实户外安全优先；游戏数值和素材不得冒充实时景区信息。
- 不引入 Kafka、Redis 集群、向量数据库或额外中间件，除非另立需求。

## 5. 已执行数据库

本地 `trailmate` 库已执行 V1–V6，不使用 Flyway：

- V1 用户、档案、登录日志。
- V2 装备与准备状态。
- V3 冒险场景、地点、连接、实例、状态、日志、库存。
- V4 任务、事件、触发记录、NPC。
- V5 AI 调用日志。
- V6 地点相册：`adventure_location_photo`，已写入 20 条节点图片。

如 DSH 继续使用同一台机器和同一个 MySQL，无需再次迁移数据库；新环境需自行注入连接信息并执行 V1–V6。

## 6. 本地资源

Git 已包含 Web 运行资源：

- `trailmate-web/public/scenes/haizigou/`：20 张 WebP、10 个 MP4。
- `trailmate-web/public/actions/tsunade/`：5 张动作 WebP。

原始用户素材：

- `pictures/` 约 16.46 MB，被 `.gitignore` 忽略。
- 只在同一工作目录继续使用时仍可访问；复制仓库到其他位置时需另行复制。
- 原始图片来自小红书网页版，仅用于本地练习；如需公开发布必须重新确认授权。

## 7. 环境与启动

必需环境：

- JDK 21：`D:\devtools\jdk21\jdk-21.0.12.1`
- Maven 3.9.x
- Node.js 24 / npm 11
- MySQL 8，本机后端端口 `18080`

验证命令：

```powershell
$env:JAVA_HOME = 'D:\devtools\jdk21\jdk-21.0.12.1'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
cd trailmate-server
mvn clean install

cd ..\trailmate-web
npm.cmd run test:unit -- --run
npm.cmd run build

cd ..
powershell -ExecutionPolicy Bypass -File scripts/sprint6-smoke.ps1
powershell -ExecutionPolicy Bypass -File scripts/journey-gallery-smoke.ps1
```

启动前通过环境变量或本地未跟踪配置提供：

- `TRAILMATE_DB_URL`
- `TRAILMATE_DB_USERNAME`
- `TRAILMATE_DB_PASSWORD`
- `AI_API_KEY`
- `AI_BASE_URL`
- `AI_MODEL`

不得把真实密码、API Key、令牌或 `.dsh/.credentials.yaml` 复制进仓库。

## 8. 最近验证证据

- 后端：`mvn clean package -DskipTests` 成功；按用户要求，后端单元测试已删除。
- 前端：`npm.cmd run build` 成功，仅保留 Element Plus chunk 体积警告。
- 测试代码：后端单元测试与本次新增的 SSE 解析测试已移除，项目不再维护测试代码。
- 路线相册冒烟：7/7 通过。
- Sprint 4 主链路回归：18/18 通过。
- Sprint 5 回归：14/14 通过。
- Sprint 6 冒烟：可用与降级两种模式均 13/13 通过（`SPRINT6_SMOKE_OK`）。
- Playwright：
  - 7 节点路线、到达点亮、左右切图和 MP4 播放正常。
  - 三栏布局中路线/相册/动作联动正常。
  - 动作弹窗默认隐藏，点击休息后弹窗；确认前体力不变，确认后 80→95。
  - Sprint 6 前端未执行浏览器 E2E（本机未安装 Playwright）；已用 `npm.cmd run build` 与后端 SSE 联调验证。
  - 浏览器 console error 为 0。

## 9. Codex 相关会话

| Thread ID | 标题 | 迁移价值 |
|---|---|---|
| `01a21d73-1d9c-7b11-802d-57d71f65319d` | 为冒险节点添加热门地点照片 | 当前功能设计、照片路线、三栏联动、动作萌图的主要决策 |
| `01a21d3a-a977-7932-9989-08c88dfcb681` | 检查配置并启动项目 | 本机配置和启动排障背景 |
| `01a21d50-b122-7521-8a8d-213af3ff8257` | 停止服务端 | 本地进程管理背景 |

DeepSeek Harness 目前没有官方 Codex 会话导入命令。本文件是新 DSH 会话的摘要式交接来源；如需逐字历史，应另做只读导出，不建议手工修改 DSH 内部 `session.v4.jsonl.zstd`。

首次 DSH 会话已于 2026-11-28 完成，模型用时约 25 秒，明确确认以下约束：未修改文件、未启动服务、未连接数据库、未读取或输出密钥。

## 10. 迁移后任务进展

Sprint 6 已于 2026-11-28 完成：

- `POST /api/ai/leader/stream` SSE 流式对话，`meta/tool/delta/done` 事件。
- 四个只读工具与 `ToolContext` 权限注入；空/超长问题、非法场景编码与异常参数拒绝。
- 空闲/总时长超时、客户端断开取消、`ai_call_log` 记录与状态不变验证。
- 前端流式 AI 面板、工具标签、停止生成与降级提示。

下一步从 Sprint 7 开始：

- 对话记忆与 Advisor 链路。
- 可信户外知识资料、Embedding / VectorStore / Retriever。
- RAG 回答附来源与核验提示；安全提示不被剧情覆盖。

在开始实现前，先检查工作区是否干净，并重新阅读 `AGENTS.md` 和对应 API/AI 文档。
