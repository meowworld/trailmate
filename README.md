# 山野同行 TrailMate

面向用户的沉浸式徒步冒险 Web 应用。第一版以四姑娘山海子沟为核心场景：建立徒步者档案、准备装备、进入旅程、执行行动、保存记录并查看总结。

> TrailMate 是游戏化虚拟体验，不是真实户外向导、气象服务或救援系统。真实户外决策请以景区公告、现场向导和专业判断为准。

## 当前状态

- Sprint 0 环境准备：已完成。
- Sprint 1 基础工程与用户系统：已完成。
  - 后端单服务、MySQL、SaToken 注册/登录/登出/当前用户、徒步者档案 CRUD。
  - 前端登录/注册/档案页面、路由守卫、账户区。
  - 冒烟脚本 10 项通过，Playwright 端到端验证通过。
- Sprint 2 装备与行前准备：已完成。
  - `gear` 功能包（`com.trailmate.gear`）、V2 表与 10 项种子装备、`/preparation` 页面。
  - 单元测试 3 项、冒烟 12 项通过，Playwright 验证通过。
- Sprint 3 冒险引擎：已完成。
  - `adventure` 功能包、V3 表与海子沟种子（1 场景、7 地点、12 条连接）、`/adventure/:instanceId?` 页面。
  - 规则引擎、乐观锁、requestId 幂等、active_token 唯一；单元测试共 7 项、冒烟 26 项通过，Playwright 验证通过。
- Sprint 4 任务、事件与 NPC：已完成。
  - `event` 功能包、V4 表（任务/事件/NPC）与海子沟种子、`/journey/:instanceId/summary` 总结页。
  - 旅程视图任务面板/此地人物/最近见闻；任务进度规则单测 4 项、冒烟 18 项通过，Playwright 全链路验证通过。
- Sprint 5 Spring AI 基础接入：已完成。
  - `ai` 功能包、V5 `ai_call_log`；AI 状态、领队问答、装备建议、旅程解读四个接口，未配置 Key 时全部降级。
  - 单元测试 8 项、冒烟 14 项通过；冒险页 AI 面板与总结页 AI 解读，Playwright 验证降级 UI，Sprint 1-4 回归通过。
- 路线节点相册体验补强：已完成。
  - V6 `adventure_location_photo`，7 个海子沟节点共配置 20 张本地参考图与 10 个动图；到达节点后由服务端足迹自动点亮相册。
  - 冒险页采用左路线、中相册、右动作三栏联动；支持节点切换、照片左右查看与动图；足迹冒烟 7 项与 Playwright 验证通过。
  - 图片为本地练习用游戏意境参考，已在页面标注，不代表实际地点实时画面。
- 非地点动作萌图体验：已完成。
  - 右侧顶部优先展示地点与动作选择，当前位置/体力卡置底；点击休息、饮水、进食、探索、观察后弹窗展示纲手同人动作卡。
  - 动作图片只影响展示，体力、时间与物资仍完全由 Java 规则结算。
- Sprint 6 流式对话与 Tool Calling：已完成。
  - `POST /api/ai/leader/stream` SSE 输出 `meta/tool/delta/done`，支持增量显示、停止生成、超时与断连取消。
  - 四个只读工具（当前状态、可用行动、装备清单、场景信息）通过服务端 `ToolContext` 注入登录用户，工具不写库；非法参数与越权被拒绝。
  - 后端构建与 `scripts/sprint6-smoke.ps1` 13 项在可用/降级两种模式通过，Sprint 4/5 冒烟回归通过；按用户要求不保留单元测试代码。
- DeepSeek Harness 迁移：已完成。
  - TrailMate 现有目录已登记为 DSH workspace；首个交接会话已经只读确认架构、数据库、资源和 Sprint 6 下一步。
- 下一步：Sprint 7 Memory 与 RAG（见 `docs/09-development-roadmap.md`）。

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Java 21、Spring Boot 4.2.0、MyBatis-Plus 3.5.18、SaToken 1.46.0、SpringDoc 3.2.1、MySQL 8 |
| 前端 | Vue 3.5、TypeScript 6、Vite 8、Vue Router 5、Pinia 4、Element Plus 2、Axios |
| AI（Sprint 5-6 已接入） | Spring AI 2.1.0、OpenAI-compatible API、SSE、只读 Tool Calling（未配置 Key 自动降级） |
| 数据库迁移 | `database/` 下手动版本化 SQL（不使用 Flyway） |

版本细节与兼容性说明见 [docs/04-technology-stack.md](docs/04-technology-stack.md)。

## 目录结构

```text
trail-mate/
├── TrailMate_Project_Plan.md     # 总纲：决策、状态、导航
├── AGENTS.md                     # AI IDE 工作约定
├── README.md
├── docs/                         # 产品、架构、数据库、AI、规范、路线
├── prompts/                      # 可执行任务卡
├── database/                     # V1、V2… 手动 SQL 脚本
├── scripts/                      # 冒烟与验证脚本
├── trailmate-server/                 # 单模块 Spring Boot 服务
│   ├── pom.xml
│   └── src/main/java/com/trailmate/
│       ├── TrailMateApplication.java
│       ├── common/                   # 统一响应、异常
│       ├── config/                   # SaToken、OpenAPI
│       ├── handler/                  # 全局异常
│       ├── system/                   # 用户、认证、健康检查
│       ├── hiker/                    # 徒步者档案
│       ├── gear/                     # 装备与行前准备
│       ├── adventure/                # 冒险引擎：场景、旅程、行动、日志
│       ├── event/                    # 任务、事件、NPC 静态资料
│       └── ai/                       # AI 状态、流式领队、只读工具、建议与降级
└── trailmate-web/
```

## 环境要求

- JDK 21（本机 `D:\devtools\jdk21\jdk-21.0.12.1`）。
- Maven 3.9.x（本机 3.9.16 已验证可构建）。
- MySQL 8（本机 8.4.7）。
- Node.js `^22.18.0 || >=24.12.0`，npm 11。

## 快速启动

### 1. 初始化数据库

```powershell
mysql -uroot -p --default-character-set=utf8mb4 -e "source database/V1__init_user_and_hiker.sql"
mysql -uroot -p --default-character-set=utf8mb4 -e "source database/V2__gear_and_preparation.sql"
mysql -uroot -p --default-character-set=utf8mb4 -e "source database/V3__adventure_engine.sql"
mysql -uroot -p --default-character-set=utf8mb4 -e "source database/V4__mission_event_npc.sql"
mysql -uroot -p --default-character-set=utf8mb4 -e "source database/V5__ai_call_log.sql"
mysql -uroot -p --default-character-set=utf8mb4 -e "source database/V6__adventure_location_gallery.sql"
```

PowerShell 不支持 `<` 输入重定向；在 cmd.exe 中也可用 `mysql -uroot -p < database\V1__init_user_and_hiker.sql`。

V1 创建 `trailmate` 库与用户/档案/登录日志表；V2 创建装备表与 10 项装备种子；V3 创建冒险引擎 7 张表与海子沟种子；V4 创建任务/事件/NPC 4 张表与海子沟主线种子；V5 创建 `ai_call_log`；V6 创建地点相册表并绑定用户本地参考图。脚本均可重复执行，已执行脚本不可修改，后续变更新增 V7+。

### 2. 启动后端

```powershell
$env:JAVA_HOME = 'D:\devtools\jdk21\jdk-21.0.12.1'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
$env:TRAILMATE_DB_PASSWORD = '<your-database-password>'
$env:AI_API_KEY = '<optional-deepseek-key>'
cd trailmate-server
mvn clean install -DskipTests
& "$env:JAVA_HOME\bin\java.exe" -jar target/trailmate-server-0.1.0-SNAPSHOT.jar
```

数据库连接通过环境变量传入（默认值与 JDBC URL 写在 `trailmate-server/src/main/resources/application.yml`，不要在其中提交真实密码）。未设置 `TRAILMATE_DB_PASSWORD` 时数据源连接会失败。

也可使用：

```powershell
mvn spring-boot:run
```

### 3. 启动前端

```powershell
cd trailmate-web
npm.cmd install --legacy-peer-deps
npm.cmd run dev
```

### 4. 访问与验证

- 前端：<http://localhost:5173>
- 健康检查：<http://localhost:18080/api/system/health>
- Swagger UI：<http://localhost:18080/swagger-ui.html>
- 联调冒烟：

```powershell
powershell -ExecutionPolicy Bypass -File scripts/sprint1-smoke.ps1
powershell -ExecutionPolicy Bypass -File scripts/sprint2-smoke.ps1
powershell -ExecutionPolicy Bypass -File scripts/sprint3-smoke.ps1
powershell -ExecutionPolicy Bypass -File scripts/sprint4-smoke.ps1
powershell -ExecutionPolicy Bypass -File scripts/sprint5-smoke.ps1
powershell -ExecutionPolicy Bypass -File scripts/sprint6-smoke.ps1
powershell -ExecutionPolicy Bypass -File scripts/journey-gallery-smoke.ps1
```

## 配置

数据库连接通过环境变量传入，真实密码不写入仓库：

| 变量 | 默认值 | 说明 |
|---|---|---|
| `TRAILMATE_DB_URL` | `jdbc:mysql://127.0.0.1:3306/trailmate?...` | JDBC URL |
| `TRAILMATE_DB_USERNAME` | `root` | 数据库账号 |
| `TRAILMATE_DB_PASSWORD` | 空 | 数据库密码（必填，未设置则启动后连接失败） |

AI 接入（Sprint 5）已切换为 DeepSeek Chat，通过环境变量覆盖，Key 未配置时自动降级：

| 变量 | 默认值 | 说明 |
|---|---|---|
| `AI_API_KEY` | `trailmate-ai-inactive`（降级） | 模型密钥；未设置或为占位值时判定不可用并降级 |
| `AI_BASE_URL` | `https://api.deepseek.com` | DeepSeek OpenAI-compatible Base URL |
| `AI_MODEL` | `deepseek-chat`（不可用时状态显示 `inactive`） | 模型名称 |

流式对话超时通过 `trailmate.ai.stream-timeout-seconds` 配置（默认 60s），空闲超时沿用 `trailmate.ai.timeout-seconds`（默认 15s）。

## 文档导航

| 文档 | 内容 |
|---|---|
| [TrailMate_Project_Plan.md](TrailMate_Project_Plan.md) | 总纲、决策记录、当前状态 |
| [AGENTS.md](AGENTS.md) | AI IDE 工作约定与红线 |
| [docs/01-project-overview.md](docs/01-project-overview.md) | 产品概览与成功标准 |
| [docs/02-product-requirements.md](docs/02-product-requirements.md) | PRD、用户故事、MVP 验收 |
| [docs/03-system-architecture.md](docs/03-system-architecture.md) | 架构、状态机、并发 |
| [docs/04-technology-stack.md](docs/04-technology-stack.md) | 版本基线与环境注意事项 |
| [docs/05-database-design.md](docs/05-database-design.md) | 表结构与 V1-V6 变更 |
| [docs/06-spring-ai-design.md](docs/06-spring-ai-design.md) | AI 边界、工具白名单、评估 |
| [docs/07-engineering-conventions.md](docs/07-engineering-conventions.md) | 分层、API、安全、前端规范 |
| [docs/08-safety-and-content-boundaries.md](docs/08-safety-and-content-boundaries.md) | 户外安全与内容边界 |
| [docs/09-development-roadmap.md](docs/09-development-roadmap.md) | Sprint 计划、DoD、风险 |
| [docs/10-api-and-state-design.md](docs/10-api-and-state-design.md) | 现有与计划 API、行动规则 |
| [docs/11-testing-strategy.md](docs/11-testing-strategy.md) | 测试分层与验收计划 |
| [docs/12-route-gallery-assets.md](docs/12-route-gallery-assets.md) | 路线相册素材、标注与转换约定 |
| [docs/13-action-moments.md](docs/13-action-moments.md) | 非地点动作萌图、映射与素材边界 |
| [docs/14-deepseek-harness-handoff.md](docs/14-deepseek-harness-handoff.md) | DeepSeek Harness 迁移交接 |
| [prompts/README.md](prompts/README.md) | 任务卡索引 |

## 开发约定（摘要）

- 一次只做一个任务，先计划再改代码。
- Java 是游戏状态与规则的唯一权威；LLM 不写状态、不执行 SQL。
- 认证身份从 SaToken 获取，不信任客户端 userId。
- 确定性操作（喝水、休息、移动结算）不调用模型。
- 每个任务完成后运行构建与测试，如实汇报结果。
- Windows 环境：使用 `npm.cmd`；构建前设置 `JAVA_HOME`；脚本使用带 BOM 的 UTF-8。

完整约定见 [AGENTS.md](AGENTS.md) 与 [docs/07-engineering-conventions.md](docs/07-engineering-conventions.md)。

## 免责声明

TrailMate 中的天气、路况、体力、海拔、距离、开放状态均为虚拟设定，不代表真实情况。请勿将游戏内容作为真实户外行动依据。
