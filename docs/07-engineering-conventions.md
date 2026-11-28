# 07 — 工程规范

> 状态：生效中 · 最后更新：2026-11-28

## 1. 后端分层

每个业务模块采用：

```text
com.trailmate.<module>
├── controller      HTTP 参数接收、校验、响应封装
├── service         业务编排、事务边界
│   └── impl
├── mapper          持久化访问
├── entity          数据库实体
├── dto
│   ├── request
│   └── response
├── enums           受控枚举
└── config          模块内配置（如需要）
```

规则：

- Controller 不写业务逻辑，不直接调用 Mapper。
- Service 负责规则与事务；跨模块调用服务接口，不直接引用对方 Mapper。
- DTO、Command、Query、Entity 分离；Entity 不作为 API 响应。
- 不要求每个模块一开始创建全部目录，按功能增加。

### 1.1 方法注释

- Java Controller、Service、规则方法、上下文加载和 DTO 映射方法使用 Javadoc，说明职责、关键规则、参数、返回值及必要副作用。
- TypeScript API、Store、路由守卫和 Vue 页面函数使用 JSDoc，说明请求契约、状态变化、失败处理及用户可见结果。
- 注释解释“为什么”和业务边界，不复述代码逐行行为；纯 record、实体 getter/setter 等无业务语义的访问器不批量添加模板注释。
- 涉及事务、幂等、乐观锁、权限、AI 降级、安全提示和敏感数据的方法，必须在注释中写明约束。

## 2. API 规范

- URL 使用资源语义：`/api/hikers/profile`、`/api/adventures/{id}/actions`。
- 请求/响应用 DTO（Java record），参数校验用 Jakarta Validation。
- 认证身份由 `StpUtil.getLoginIdAsLong()` 获取，不信任客户端 userId。
- 分页参数设置上限（建议 `pageSize <= 50`），避免无限制查询。
- 错误码稳定可定位；不使用裸字符串作为业务分支依据。

### 统一响应

`com.trailmate.common.api.Result`：

```java
public record Result<T>(Integer code, String message, T data) {

    public static <T> Result<T> success(T data) {
        return new Result<>(0, "success", data);
    }

    public static Result<Void> success() {
        return new Result<>(0, "success", null);
    }

    public static <T> Result<T> fail(Integer code, String message) {
        return new Result<>(code, message, null);
    }
}
```

### 错误码

`com.trailmate.common.api.ErrorCodes`：400、401、403、404、409、500。

| 场景 | HTTP | 响应体 code |
|---|---|---|
| 参数校验失败 / 请求体无法解析 | 400 | 400 |
| 未登录 / 令牌失效（NotLoginException） | 401 | 401 |
| 凭证错误 / 账号禁用 / 资源不存在 / 状态冲突（BizException） | 200 | 401 / 403 / 404 / 409 |
| 未处理异常 | 500 | 500 |

说明：`BizException` 一律返回 HTTP 200 + 业务 code，前端以响应体 `code` 判断；仅未登录、参数校验与未处理异常使用 HTTP 语义状态码。新增接口沿用此约定；如后续统一改造为 HTTP 语义状态码，需前后端同步评估。

### 全局异常

`GlobalExceptionHandler` 统一处理：

- `BizException` → 业务 code + message。
- `NotLoginException` → HTTP 401。
- `MethodArgumentNotValidException` → HTTP 400，字段错误拼接。
- `HttpMessageNotReadableException` → HTTP 400。
- 其他 `Exception` → HTTP 500，日志记录堆栈。

## 3. MyBatis-Plus

- Boot 4 使用 `mybatis-plus-spring-boot4-starter`。
- Mapper 扫描在启动类显式列包名：

```java
@MapperScan({
    "com.trailmate.system.mapper",
    "com.trailmate.hiker.mapper",
    "com.trailmate.gear.mapper",
    "com.trailmate.adventure.mapper",
    "com.trailmate.event.mapper",
    "com.trailmate.ai.mapper"
})
```

新增模块时同步追加包名，不使用未经验证的 `com.trailmate.**.mapper`。

- 简单查询用 `LambdaQueryWrapper`；复杂 SQL 放 XML 并写集成测试。
- 动态表名、排序字段必须白名单校验，不拼接用户输入。
- 主键 `IdType.AUTO`；实体字段与下划线列名映射已开启。

## 4. 数据库与迁移

- `database/` 下脚本使用递增版本号（V1、V2…），手动执行。
- 已执行脚本不可修改；变更走新脚本。
- 本地开发与测试使用独立数据库。
- 密码、Token、API Key 通过环境变量注入，不写入仓库。
- 新增表必须同步：SQL 脚本、实体、文档 `05-database-design.md`、`database/README.md`。

## 5. 安全基线

- 密码 BCrypt 哈希（`spring-security-crypto`）。
- 认证使用 SaToken：
  - `token-name: Authorization`，`token-prefix: Bearer`。
  - 有效期 7 天，允许并发登录，不共享令牌，UUID token。
  - `/api/**` 默认需要登录，白名单：注册、登录、健康检查。
- 不放行 `OPTIONS` 以外的匿名业务接口；新增公开接口必须显式加入白名单并说明原因。
- 登录失败与禁用写 `sys_login_log`，不记录密码。
- CORS 只开放实际前端来源；开发期依赖 Vite 代理，不随意放开 `*`。
- 前端令牌存 `localStorage`，存在 XSS 风险；不渲染未经过滤的 HTML，后续评估 HttpOnly Cookie 方案。
- 不在日志、异常消息、API 响应中输出密码、令牌、数据库结构。
- AI 工具只允许只读查询；登录用户必须由服务端 `ToolContext` 注入，不能作为模型可见参数。
- 流式响应结束必须以服务端 `done` 事件为准，不能用客户端拼接结果替代最终校验文本。
- 生产环境必须 HTTPS，使用最小权限数据库账号。

## 6. 前端规范

### 目录（现状）

```text
src/
├── api/          http.ts、auth.ts、hiker.ts、system.ts、adventure.ts、ai.ts
├── assets/       main.css
├── components/
│   └── adventure/ JourneyRouteMap.vue、LocationGallery.vue
├── data/         actionMoments.ts（仅前端动作展示映射）
├── router/       index.ts（含守卫）
├── stores/       auth.ts
├── views/
│   ├── HomeView.vue / AboutView.vue
│   ├── auth/     LoginView.vue、RegisterView.vue
│   ├── hiker/    ProfileView.vue
│   ├── preparation/ PreparationView.vue
│   ├── adventure/  AdventureView.vue
│   └── journey/    JourneySummaryView.vue
└── main.ts
```

后续按需增加 `layouts/`。

### 约定

- Axios 封装在 `api/http.ts`：统一 baseURL、超时、Bearer 注入、`unwrapApi` 解包。
- 业务错误抛出 `Error(message)`，页面用 `ElMessage` 提示。
- Pinia `auth` store 管理 token/user/初始化；刷新时 `ensureUser` 恢复会话。
- 路由守卫：`requiresAuth` 未登录跳登录并带 `redirect`；已登录访问登录/注册跳档案。
- 服务器返回的旅程状态是权威数据，前端不自行提交最终数值。
- 路线节点状态只消费服务端 `routeNodes`；相册是否解锁必须使用 `visited/current`，不能根据地点排序自行推断。
- 本地静态图片/动图放在 `public/scenes/<scene>/` 并使用稳定英文文件名；数据库保存以 `/` 开头的 Web 路径。
- 导入照片统一标注“游戏意境参考”，不得把其他地区素材描述为目标地点实景。
- 非移动动作萌图默认隐藏，点击动作后在弹窗中展示；图片只影响展示，不得据此计算或覆盖服务端体力、时间、物资，MOVE 不使用角色动作图。
- AI 流式对话使用 `fetch + ReadableStream` 解析 SSE（EventSource 不支持 POST/Bearer）；用 `AbortController` 支持停止生成与页面卸载取消，`done.reply` 到达后覆盖增量文本。
- Element Plus 当前全量注册；新增组件优先按需评估，逐步优化包体积。
- 表单校验规则必须与后端 DTO 保持一致。

## 7. 日志与可观测性

- 使用 SLF4J，不 `System.out`。
- 业务异常记录必要上下文，但不记录敏感字段。
- 登录日志落库；AI 调用日志落 `ai_call_log`（仅元数据，不含对话原文与密钥）。
- AI 请求/响应排查使用 Spring AI 内置 `SimpleLoggerAdvisor`，并仅在本地将 `org.springframework.ai` 设为 `DEBUG`；开启后会输出 Prompt/Completion 内容，生产环境默认关闭或实施脱敏与受控访问。
- 健康检查 `/api/system/health` 返回应用与数据库状态。
- 关键行动结算记录 `request_id`、版本前后值，便于复盘。

## 8. 构建、测试与验证

后端：

```powershell
$env:JAVA_HOME = 'D:\devtools\jdk21\jdk-21.0.12.1'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
cd trailmate-server
mvn clean install -DskipTests
```

前端：

```powershell
cd trailmate-web
npm.cmd run build
```

联调冒烟：

```powershell
powershell -ExecutionPolicy Bypass -File scripts/sprint1-smoke.ps1
powershell -ExecutionPolicy Bypass -File scripts/journey-gallery-smoke.ps1
```

要求：每个任务完成后运行相关构建与测试；无法运行时说明原因，不伪造结果。

## 9. 本机环境注意事项

- 默认 `java` 可能是 17，构建前设置 `JAVA_HOME` 为 JDK 21。
- `npm.ps1` 可能被策略阻止，统一使用 `npm.cmd`。
- npm 11 安装使用 `--legacy-peer-deps` 规避 peer 解析问题。
- 运行中的 jar 在 Windows 上被锁定，重新构建前先停止进程。
- Windows PowerShell 5.1 读取无 BOM 的 UTF-8 `.ps1` 会乱码，脚本保存为带 BOM 的 UTF-8。

## 10. 任务工作流

1. 一次只做一个明确任务，先说明计划、涉及文件和关键设计。
2. 不顺手重构无关模块。
3. 实现后运行构建与测试，检查关键错误路径。
4. 更新受影响的文档与任务卡。
5. 汇报：新增/修改文件、关键实现、真实构建结果、遗留问题。
6. 需求与文档冲突时先指出并询问，不静默改架构。

## 11. 代码审查清单

- 是否信任了客户端 userId 或最终数值？
- 是否有事务边界与并发控制？
- 是否新增了公开接口而未更新白名单？
- 是否把敏感信息写入日志或响应？
- 是否违反 AI 边界（模型写状态/任意 SQL）？
- 是否新增依赖但未更新 `04-technology-stack.md`？
- 是否更新了数据库脚本与文档？
- 构建、测试是否实际通过？
