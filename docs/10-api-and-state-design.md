# 10 — API 与游戏状态设计

> 状态：当前 API 已实现至 Sprint 6（AI 流式与只读工具）与路线节点相册体验补强 · 最后更新：2026-11-28

## 1. 通用约定

- Base URL：`http://localhost:18080/api`（前端经 Vite 代理 `/api`）。
- Content-Type：`application/json; charset=utf-8`。
- 认证：除白名单外，请求头 `Authorization: Bearer <token>`。
- 身份：服务端通过 SaToken 获取，禁止客户端传 userId 作为身份依据。
- 统一响应：`{ "code": 0, "message": "success", "data": ... }`。
- 时间：ISO-8601 本地时间（`Asia/Shanghai`），如 `2026-11-27T16:04:16`。
- 幂等：写操作在适用场景携带 `requestId`（客户端 UUID）。
- 错误语义：`BizException`（凭证错误、重复注册、资源不存在、状态冲突等）返回 **HTTP 200 + 响应体业务 `code`**；未登录由 `NotLoginException` 返回 HTTP 401；参数校验与未处理异常返回 HTTP 400/500。前端一律以响应体 `code` 判断。

## 2. 当前已实现 API

### 2.1 健康检查（公开）

`GET /api/system/health`

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "status": "UP",
    "application": "trailmate",
    "database": "UP",
    "serverTime": "2026-11-27T16:04:30+08:00"
  }
}
```

### 2.2 注册（公开）

`POST /api/auth/register`

```json
{
  "username": "trail_hiker_001",
  "password": "Trail1234",
  "nickname": "山野测试者"
}
```

校验：用户名 3-50 位字母/数字/下划线；密码 8-64 位且同时包含字母与数字；昵称 <=50。

成功：`data = { token, user: { id, username, nickname } }`，注册后自动登录。
失败：用户名重复，响应体 `code=409`（HTTP 200）。

### 2.3 登录（公开）

`POST /api/auth/login`

```json
{ "username": "trail_hiker_001", "password": "Trail1234" }
```

成功：`data = { token, user }`；失败：响应体 `code=401`（凭证错误）或 `code=403`（账号禁用），HTTP 状态均为 200。均写登录日志。

### 2.4 当前用户（需登录）

`GET /api/auth/me`

```json
{ "code": 0, "message": "success", "data": { "id": 1, "username": "trail_hiker_001", "nickname": "山野测试者" } }
```

用户不存在时使会话失效并返回 401。

### 2.5 登出（需登录）

`POST /api/auth/logout` → `data = null`。

### 2.6 查询档案（需登录）

`GET /api/hikers/profile`

- 有档案：`data = HikerProfile`。
- 无档案：`data = null`（不返回 404，便于前端判断首次建档）。

### 2.7 创建档案（需登录）

`POST /api/hikers/profile`

```json
{
  "experienceLevel": "INTERMEDIATE",
  "fitnessLevel": "MEDIUM",
  "adventureStyle": "BALANCED",
  "personality": "安静观察，谨慎稳健"
}
```

- 枚举：`BEGINNER/INTERMEDIATE/ADVANCED/EXPERT`、`LOW/MEDIUM/HIGH`、`RELAXED/BALANCED/CHALLENGING`。
- 已存在返回响应体 `code=409`。
- 创建后 `profileCompleted=true`。

### 2.8 更新档案（需登录）

`PUT /api/hikers/profile`，请求同创建；不存在返回响应体 `code=404`。

响应：

```json
{
  "id": 1,
  "experienceLevel": "INTERMEDIATE",
  "fitnessLevel": "MEDIUM",
  "adventureStyle": "BALANCED",
  "personality": "安静观察，谨慎稳健",
  "profileCompleted": true,
  "createTime": "2026-11-27T16:04:16",
  "updateTime": "2026-11-27T16:04:16"
}
```

## 3. Sprint 2 API（装备与行前准备，已实现）

### 3.1 装备目录

`GET /api/gear/catalog`

返回上架装备及当前用户准备状态：

```json
{
  "items": [
    {
      "gearItemId": 1,
      "code": "hiking_boots",
      "name": "登山鞋",
      "category": "FOOTWEAR",
      "description": "防滑、包裹性好的徒步鞋",
      "required": true,
      "prepared": false
    }
  ]
}
```

### 3.2 准备清单与汇总

`GET /api/gear/checklist`

```json
{
  "items": [],
  "summary": {
    "total": 10,
    "prepared": 6,
    "requiredTotal": 5,
    "requiredPrepared": 3,
    "requiredMissing": ["rain_jacket", "headlamp"],
    "ready": false
  }
}
```

### 3.3 更新准备状态

`PUT /api/gear/checklist/{gearItemId}`

```json
{ "prepared": true }
```

- 装备不存在/停用返回 404。
- 重复提交幂等；使用 `INSERT ... ON DUPLICATE KEY UPDATE` 或先查后写（唯一索引兜底）。
- 只能操作当前用户数据。
- 返回更新后的完整 checklist（含 summary），前端一次刷新完成状态与汇总。

## 4. Sprint 3 API（冒险引擎，已实现）

### 4.1 场景

- `GET /api/scenes`：开放场景列表，`data = { items: SceneSummary[] }`。
- `GET /api/scenes/{code}`：场景详情 + 按 `sortOrder` 排列的地点、每地点 `photos` + 安全提示；不存在或已下线返回 404。

### 4.2 开始旅程

`POST /api/adventures`

```json
{ "sceneCode": "haizigou", "requestId": "0f6f2f0e-..." }
```

成功返回完整旅程视图（见 4.4）。规则：

- 档案必须已完成。
- 必需装备必须齐全；否则返回响应体 `code=409` + `requiredMissing` 缺失项编码（首版直接阻断，不提供风险确认绕过）。
- 同一用户同一场景已有 ACTIVE/PAUSED 实例时，直接返回该实例（幂等），不重复创建。
- 初始化：起点地点、体力 100、时间预算（BALANCED 480 / RELAXED 540 / CHALLENGING 420）、饮水 2、食物 2。

### 4.3 当前与指定旅程

- `GET /api/adventures/active`：无活动旅程时 `data = null`。
- `GET /api/adventures/{id}`：校验归属，返回旅程视图。

### 4.4 旅程视图

```json
{
  "instanceId": 12,
  "status": "ACTIVE",
  "scene": { "code": "haizigou", "name": "四姑娘山 · 海子沟" },
  "currentLocation": { "id": 3, "code": "guozhuangping", "name": "锅庄坪", "altitudeM": 3400 },
  "playerState": {
    "energy": 86,
    "maxEnergy": 100,
    "timeRemainingMin": 412,
    "waterUnits": 2,
    "foodUnits": 2,
    "version": 3
  },
  "availableActions": [
    { "type": "MOVE", "targetLocationId": 4, "targetLocationName": "朝山坪", "label": "前往朝山坪", "durationMin": 40, "energyCost": 12 },
    { "type": "REST", "targetLocationId": null, "label": "原地休息", "durationMin": 20, "energyCost": null },
    { "type": "DRINK", "targetLocationId": null, "label": "喝水", "durationMin": 2, "energyCost": null }
  ],
  "routeNodes": [
    {
      "location": {
        "id": 1,
        "code": "goukou",
        "name": "沟口",
        "altitudeM": 3200,
        "sortOrder": 10,
        "photos": [
          {
            "id": 1,
            "imageUrl": "/scenes/haizigou/01-goukou-valley.webp",
            "motionUrl": "/scenes/haizigou/01-goukou-valley.mp4",
            "caption": "雪山与草甸",
            "altText": "山谷草甸与远处雪山的徒步意境参考图",
            "sortOrder": 1
          }
        ]
      },
      "visited": true,
      "current": true,
      "explored": false
    }
  ],
  "latestLogs": [],
  "missions": [
    {
      "missionId": 1,
      "code": "main_reach_end",
      "name": "抵达犀牛海",
      "description": "从沟口出发，沿开放路线向上，最终安全抵达犀牛海。",
      "objectiveType": "REACH_END",
      "objectiveValue": 1,
      "progress": 0,
      "completed": false,
      "rewardText": "海子沟主线完成：你走到了旅程的终点。"
    }
  ],
  "currentNpcs": [
    {
      "id": 1,
      "code": "npc_ranger_amu",
      "name": "护林员·阿木",
      "role": "安全引导",
      "description": "在沟口核对装备、提醒天气变化的护林员。……（游戏设定角色）",
      "safetyNote": "NPC 为游戏角色；现实出行请以景区公告与现场管理为准。"
    }
  ],
  "latestEvents": [
    {
      "recordId": 22,
      "eventId": 1,
      "code": "goukou_notice",
      "title": "栈道旁的告示",
      "triggerType": "EXPLORE",
      "locationId": 1,
      "locationName": "沟口",
      "narrative": "木栈道入口立着一块提示牌：……",
      "safetyNote": null,
      "triggeredAt": "2026-11-27T17:25:26"
    }
  ],
  "startedAt": "2026-11-27T17:00:00",
  "endedAt": null,
  "endReason": null,
  "narrative": "草甸缓坡，经幡在风中作响。",
  "safetyTip": "本体验为游戏化模拟，数值均为虚拟设定。"
}
```

`playerState.version` 是客户端行动请求 `expectedVersion` 的唯一来源；暂停/继续/结束不递增版本，只有行动递增。`availableActions` 由服务端按状态与资源计算，非 ACTIVE 时为空数组。`routeNodes` 是路线相册的唯一解锁依据：起点默认 `visited=true`，后续节点由移动日志变为已到达，`EXPLORE` 后 `explored=true`。

### 4.5 执行行动

`POST /api/adventures/{id}/actions`

```json
{
  "actionType": "MOVE",
  "targetLocationId": 4,
  "requestId": "6d1d9b7a-...",
  "expectedVersion": 3
}
```

处理：

1. 校验归属与状态（仅 ACTIVE 可行动）。
2. 校验 `expectedVersion` 与实例版本；不一致返回响应体 `code=409`。
3. 按规则计算变化，写行动日志并更新状态（同一事务）；同时触发事件（MOVE → 目标地点 ARRIVE，EXPLORE → 当前地点 EXPLORE），事件摘要追加到 `result_summary`。
4. 返回 `{ adventure: 新旅程视图, summary: 本次结果摘要 }`。

`requestId` 重复时返回首次结果，不重复结算。资源不足、目的地不连通、重复探索等非法行动返回响应体 `code=409`。

### 4.6 行动日志

`GET /api/adventures/{id}/logs?page=1&pageSize=20`

按时间倒序，`pageSize` 上限 50。

### 4.7 暂停 / 继续 / 结束

- `POST /api/adventures/{id}/pause`：ACTIVE → PAUSED。
- `POST /api/adventures/{id}/resume`：PAUSED → ACTIVE。
- `POST /api/adventures/{id}/end`：

```json
{ "reason": "user_abort" }
```

ACTIVE/PAUSED → ABORTED，记录 `endedAt`、`endReason`（默认 `user_abort`），释放 `activeToken`。抵达终点地点时由行动结算自动置为 COMPLETED（`endReason=reached_end`）；体力或时间归零自动 ABORTED（`energy_exhausted`/`time_exhausted`）。

### 4.8 旅程总结

`GET /api/adventures/{id}/summary`

仅本人可访问（非本人 404）。进行中的旅程也可查看；`durationMinutes` 仅在结束后返回。

```json
{
  "instanceId": 12,
  "status": "COMPLETED",
  "scene": { "code": "haizigou", "name": "四姑娘山 · 海子沟" },
  "finalLocation": { "id": 7, "code": "xiniuhai", "name": "犀牛海", "altitudeM": 4300 },
  "playerState": { "energy": 16, "maxEnergy": 100, "timeRemainingMin": 145, "waterUnits": 2, "foodUnits": 2, "version": 10 },
  "startedAt": "2026-11-27T17:25:21",
  "endedAt": "2026-11-27T17:26:20",
  "endReason": "reached_end",
  "durationMinutes": 1,
  "visitedLocations": [],
  "exploredLocationCount": 3,
  "missions": [],
  "events": [],
  "stats": { "actionCount": 10, "moveCount": 6, "restCount": 1, "drinkCount": 0, "eatCount": 0, "exploreCount": 3, "observeCount": 0 },
  "endingNarrative": "你已抵达「犀牛海」。游戏主线在此收束，请确认体力、时间与天气，按原路安全返程。",
  "safetyTip": "本体验为游戏化模拟，数值均为虚拟设定。"
}
```

- `visitedLocations`：起点 + 行动日志中移动的 from/to 去重，按到达顺序排列；每项含该地点 `photos`。
- `missions`：与旅程视图同构的任务进度；`events`：已触发事件（正序，含地点名）。
- `exploredLocationCount`：已探索的不同地点数。
- `stats` 全部来自行动日志计数；`endingNarrative` 按 COMPLETED / ABORTED / ACTIVE 分别生成。

### 4.9 AI 接口（Sprint 5 已实现）

所有 AI 接口均需登录；只读取旅程与装备上下文，不修改游戏状态。未配置 `AI_API_KEY` 时返回 `degraded=true` 与固定安全文案，并照常写入 `ai_call_log`（`status=DEGRADED`）。流式领队接口见 4.11。

`GET /api/ai/status`：AI 可用性与能力列表。

```json
{
  "available": false,
  "model": "inactive",
  "capabilities": ["LEADER_CHAT", "GEAR_ADVICE", "JOURNEY_SUMMARY"],
  "degradedMessage": "AI 能力暂未开放（未配置模型），核心旅程功能不受影响。"
}
```

`POST /api/ai/leader/chat`：AI 领队问答，`message` 1-500 字。

```json
{ "message": "我现在应该做什么？" }
```

返回 `reply`、`safetyTip`、`degraded`。

`POST /api/ai/gear/advice`：基于当前用户装备清单生成建议，无请求体。

```json
{
  "summary": "AI 装备建议当前不可用，以下为规则生成的检查结果。必需装备已准备 5/7，仍缺 登山杖、头灯。",
  "items": [{ "code": "headlamp", "name": "头灯", "reason": "建议出发前准备" }],
  "safetyTip": "本体验为游戏化模拟，AI 内容不构成真实户外建议；真实出行请核验官方信息并量力而行。",
  "degraded": true
}
```

`items` 的 `code` 已经字典白名单过滤。

`POST /api/ai/journey/summary`：旅程解读（进行中也可查看）。

```json
{ "instanceId": 12 }
```

返回 `summary`、`highlights`（最多 3 条）、`safetyTip`、`degraded`；非本人 404。

### 4.10 路线相册字段与内容边界

- `SceneLocationResponse` 新增 `sortOrder`、`photos`；图片按 `sortOrder` 升序返回。
- `LocationPhotoResponse`：`imageUrl` 必填，`motionUrl` 可空，`caption`/`altText` 只用于展示。
- `JourneyRouteNodeResponse`：包含完整地点和 `visited`、`current`、`explored` 三个服务端状态。
- 相册路径指向前端 `public/scenes/...` 静态资源，不新增二进制入库或第三方热链。
- 本地照片为游戏意境参考，响应不宣称为实际地点实时或实景记录；前端必须持续展示该标注。

### 4.11 AI 领队 SSE 流式接口（Sprint 6 已实现）

`POST /api/ai/leader/stream`（需登录，`Accept: text/event-stream, application/json`）

```json
{ "message": "我现在体力还剩多少？接下来能做什么？" }
```

- 成功返回 `200 text/event-stream`，按 `meta →（tool）→ delta → done` 顺序输出。
- 问题为空、超过 500 字或身份无效时仍返回 `200` SSE，但只输出 `meta` + `done`，`done.degraded=true`，不调用模型。
- 未登录由 SaToken 拦截返回 HTTP 401 JSON。
- 事件数据均为单行 JSON：

```text
event:meta
data: {"model":"deepseek-chat","available":true,"safetyTip":"本体验为游戏化模拟……"}

event:tool
data: {"name":"getCurrentAdventureStatus","label":"当前旅程状态","ok":true}

event:delta
data: {"text":"你当前体力 "}

event:done
data: {"reply":"你当前体力 100/100……","degraded":false,"truncated":false,"safetyTip":"……","tools":["当前旅程状态"],"latencyMs":1972,"promptTokens":2111,"completionTokens":260,"error":null}
```

字段语义：

- `meta.available=false` 表示模型未配置；后续 `done.degraded=true`，回复为固定安全文案。
- `tool` 仅用于前端提示，不包含查询结果；工具本身由服务端执行并做归属校验。
- `delta.text` 为增量展示；`done.reply` 是服务端校验（空白、长度 300 字）后的最终文本，客户端必须用它覆盖增量内容。
- `done.truncated=true` 表示模型输出超长已截断；`done.error` 为可展示的安全错误说明（超时/中断/参数问题），不包含堆栈或供应商细节。
- 流式空闲超时 15s、总时长默认 60s（`trailmate.ai.stream-timeout-seconds`）；客户端断开后服务端取消模型订阅，不改变游戏状态。
- 本接口不接收 `instanceId`，工具始终以当前登录用户的进行中旅程为准；非本人无法通过参数读取他人数据。

只读工具（Spring AI `ToolContext` 注入 `userId`，模型不可见）：

| 工具 | 入参 | 说明 |
|---|---|---|
| `getCurrentAdventureStatus` | 无 | 当前旅程状态、任务与叙事 |
| `getAvailableActions` | 无 | 当前候选行动 |
| `getGearChecklist` | 无 | 当前用户装备完成度与缺失项 |
| `getSceneInformation` | `sceneCode` | 场景介绍、难度、安全提示、地点列表；编码仅允许 `^[a-z][a-z0-9_]{0,39}$` |

工具只调用查询 Service，不写库；非法编码返回 `INVALID_SCENE_CODE`，不存在场景返回 `SCENE_NOT_FOUND`，内部异常返回 `QUERY_FAILED`，均不向模型暴露内部细节。

## 5. 游戏状态与行动规则（首版基线）

### 5.1 玩家状态

| 字段 | 范围 | 初始值 |
|---|---|---|
| energy | 0-100 | 100 |
| timeRemainingMin | >=0 | 480（RELAXED 540 / CHALLENGING 420） |
| waterUnits | >=0 | 2 |
| foodUnits | >=0 | 2 |

规则数值集中配置在 Java 规则表/常量中，前端只展示，不参与计算。

### 5.2 行动基线

| 行动 | 前提 | 消耗 / 收益 |
|---|---|---|
| MOVE | 当前地点有可用连接 | 按连接：时间 -duration，体力 -energyCost；到达目标地点触发 ARRIVE 事件 |
| REST | ACTIVE 且时间 >0 | 时间 -20，体力 +15（上限 100） |
| DRINK | waterUnits > 0 | 水 -1，体力 +8，时间 -2 |
| EAT | foodUnits > 0 | 食物 -1，体力 +15，时间 -15 |
| EXPLORE | 当前地点有未探索内容 | 时间 -15，体力 -10，获得探索记录；触发当前地点 EXPLORE 事件并推进任务 |
| OBSERVE | ACTIVE | 时间 -5，体力 -2，返回叙事文本 |

### 5.3 体质与风格修正（可配置）

| 因素 | 影响 |
|---|---|
| FitnessLevel.LOW | 移动体力消耗 ×1.2 |
| FitnessLevel.MEDIUM | ×1.0 |
| FitnessLevel.HIGH | ×0.85 |
| AdventureStyle.RELAXED | 初始时间 +60，探索奖励更偏叙事 |
| AdventureStyle.BALANCED | 无修正 |
| AdventureStyle.CHALLENGING | 初始时间 -60，完成奖励更高 |

### 5.4 终止条件

- 抵达终点地点 → 可完成旅程（COMPLETED）。
- 用户主动结束 → ABORTED，原因 `user_abort`。
- 体力归零或时间耗尽 → 自动安全结束，ABORTED，返回安全撤离叙事，不渲染“失败羞辱”。

## 6. 并发、幂等与权限

- 所有旅程 API 校验 `instance.user_id = 当前登录用户`，非本人统一返回 404（不泄露资源存在性）。
- 状态变更使用 `version` 乐观锁；冲突返回 409，提示刷新。
- `requestId` 在 `adventure_action_log` 建唯一索引，防重复结算。
- 开始旅程用 `active_token` 唯一索引兜底。
- 暂停/结束等状态迁移由 Java 状态机校验，非法迁移返回 409；行动更新同时校验 `status=ACTIVE`，防暂停与行动并发覆盖。

## 7. AI 接口设计原则

- Sprint 5 已实现四个 AI 接口（见 4.9）：状态、领队问答、装备建议、旅程解读；Sprint 6 增加 SSE 流式领队接口（4.11）。
- AI 对话接口独立于行动接口，不接收状态修改参数。
- 只传最小必要上下文（见 06-spring-ai-design.md）。
- 模型不可用时返回 `degraded=true` 与兜底文案，不改变游戏状态；每次调用写 `ai_call_log`。
- Sprint 6 的只读工具在服务端校验登录态、归属与参数，工具不能写库；行动执行仍走普通行动 API。
- 流式接口的 `done.reply` 是服务端最终校验结果；客户端不得把 `delta` 拼接结果作为权威数据。

## 8. 变更策略

- 已上线 API 的字段只增不删；破坏性变更需新路径或版本。
- 错误码语义保持稳定；新增错误码必须更新本文档。
- 每次新增 API 同步更新本文档、任务卡与冒烟脚本。
