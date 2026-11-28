# TrailMate AI IDE 工作约定

你正在协助开发「山野同行 TrailMate」，一个面向用户的沉浸式徒步冒险体验 Web 应用。

## 开发前必须阅读

- `README.md`
- `TrailMate_Project_Plan.md`
- `docs/01-project-overview.md`
- `docs/02-product-requirements.md`
- `docs/03-system-architecture.md`
- `docs/04-technology-stack.md`
- `docs/07-engineering-conventions.md`
- `docs/08-safety-and-content-boundaries.md`

执行具体任务时，再阅读对应的 `docs/10-api-and-state-design.md`、`docs/05-database-design.md` 或任务卡。

## 不可违背的架构原则

1. 第一版采用单服务应用，功能按包目录划分，不拆微服务。
2. Java 业务层是游戏规则、状态和存档的唯一权威来源。
3. LLM 不得直接修改角色属性、体力、物资、位置、任务进度或游戏事件状态。
4. AI 工具调用必须经过服务端权限、参数、状态和业务规则校验。
5. 用户档案、游戏存档、行动记录必须落 MySQL；不能只依赖模型上下文或 Chat Memory。
6. AI 输出优先使用结构化 DTO，并进行字段白名单、范围和枚举校验。
7. 真实户外安全优先。不得鼓励进入封闭区域、违规穿越或忽视天气、身体状况及景区管理要求。
8. 不要在代码、配置文件或提交记录中写入真实 API Key、数据库密码或令牌。
9. 不要为了“使用 AI”而让每个普通操作都调用模型。喝水、休息、物资扣减等确定性动作由 Java 规则执行。
10. 未经用户要求，不要擅自引入 Kafka、微服务、Redis 集群、向量数据库或不必要的中间件。

## 当前实现状态（2026-11-28）

- 已完成：Sprint 0 环境、Sprint 1 用户系统与档案、Sprint 2 装备与行前准备、Sprint 3 冒险引擎、Sprint 4 任务/事件/NPC 与旅程总结、Sprint 5 Spring AI 基础接入与降级、Sprint 6 SSE 流式对话与只读 Tool Calling、路线节点相册与到达点亮体验、非地点动作萌图体验。
- 后端结构：单服务 `trailmate-server`，功能包 `common`、`config`、`handler`、`system`、`hiker`、`gear`、`adventure`、`event`、`ai`。
- 认证：SaToken（`Authorization: Bearer <token>`），密码 BCrypt。
- 数据库：`database/` 下 V1-V6 已执行，不使用 Flyway。
- 前端：Vue 3 + TS + Router 5 + Pinia 4 + Element Plus；已有首页、登录、注册、档案页、行前准备页、冒险页（含路线相册、动作萌图、流式 AI 领队面板）、旅程总结页（含 AI 解读）。
- 下一步：Sprint 7 Memory 与 RAG（`docs/09-development-roadmap.md`）。

## AI IDE 执行任务的方式

- 一次只处理一个明确任务，不要顺手重构无关模块。
- 按用户要求，不再生成单元测试代码；验证以 Maven/npm 构建、现有冒烟脚本和真实/降级联调为主。
- 编码前先说明计划、涉及文件和关键设计选择。
- 优先给出可运行的完整实现，不要只给伪代码或省略号。
- 完成后运行相关 Maven/npm 构建和测试；无法运行时说明原因及待执行命令。
- 汇报新增/修改文件、关键实现、验证结果、遗留问题。
- 不要伪造构建成功、测试通过或接口可用的结果。
- 如果需求与本文档冲突，先指出冲突并询问，不要静默改变架构。
- 完成任务后更新受影响的文档、任务卡状态和路线图。

## 编码风格

- Java 使用清晰的分层和模块边界；Controller 不写业务逻辑。
- Controller 负责 HTTP 参数接收、校验和响应封装。
- Service 负责业务编排和事务边界；Mapper 负责持久化访问。
- DTO、Entity 分离，不把数据库 Entity 直接作为 API 响应。
- 对外 API 统一使用 `Result<T>`；错误码通过 `ErrorCodes` 与 `BizException`。
- 所有关键业务状态变化应有明确的状态机或规则方法。
- 时间统一使用 `Asia/Shanghai`；数据库时间字段为 `DATETIME`。
- 前端表单校验规则必须与后端 DTO 一致；服务器返回的游戏状态是权威数据。

## 构建与验证命令

```powershell
# 后端
$env:JAVA_HOME = 'D:\devtools\jdk21\jdk-21.0.12.1'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
cd trailmate-server
mvn clean install

# 前端
cd ..\trailmate-web
npm.cmd run build

# 冒烟（需后端运行）
powershell -ExecutionPolicy Bypass -File scripts/sprint1-smoke.ps1
powershell -ExecutionPolicy Bypass -File scripts/sprint2-smoke.ps1
powershell -ExecutionPolicy Bypass -File scripts/sprint3-smoke.ps1
powershell -ExecutionPolicy Bypass -File scripts/sprint4-smoke.ps1
powershell -ExecutionPolicy Bypass -File scripts/sprint5-smoke.ps1
powershell -ExecutionPolicy Bypass -File scripts/sprint6-smoke.ps1
powershell -ExecutionPolicy Bypass -File scripts/journey-gallery-smoke.ps1
```

## Windows 本机注意事项

- 默认 `java` 可能是 17，构建前必须设置 `JAVA_HOME` 指向 JDK 21。
- PowerShell 可能阻止 `npm.ps1`，统一使用 `npm.cmd`。
- npm 11 安装依赖使用 `--legacy-peer-deps`。
- 数据库密码通过 `TRAILMATE_DB_PASSWORD` 注入，不要写入 `application.yml` 或提交记录；本机后端默认端口为 18080。
- 本机 Windows 保留 TCP 端口范围 8071-8270，8080 无法绑定；前端代理与冒烟脚本统一使用 18080。
- 运行中的后端 jar 被 Windows 锁定，重新构建前先停止进程。
- Windows PowerShell 5.1 读取无 BOM 的 UTF-8 `.ps1` 会乱码；脚本保存为带 BOM 的 UTF-8。
- 将 `AI_API_KEY` 置空或设为 `trailmate-ai-inactive` 时 AI 接口按设计降级（`degraded=true`），不影响启动与核心闭环。

## 文档维护

- `TrailMate_Project_Plan.md` 只保留决策、状态、导航，不堆详细规范。
- 详细内容放 `docs/`；可执行任务放 `prompts/`。
- 已执行的数据库脚本不可修改；结构变更新增版本脚本并更新 `database/README.md`。
- 新增依赖、模块、API、表结构、枚举值必须在同一任务内更新对应文档。
- 文档与代码冲突时，以经过验证的代码与实际构建结果为准，同时立即修正文档。
