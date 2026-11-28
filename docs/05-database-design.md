# 05 — 数据库设计

> 状态：生效中 · 最后更新：2026-11-28
> 当前版本：V1-V6 已执行。

## 1. 数据库原则

- MySQL 8，字符集 `utf8mb4`，排序规则 `utf8mb4_0900_ai_ci`。
- 使用 `database/` 下按顺序编号的 SQL 脚本管理结构，由开发者手动执行；不使用 Flyway。
- 已执行过的脚本不可直接修改；新增变更通过新建后续版本脚本（V7+）演进。
- 游戏存档和业务事实由数据库保存，不依赖模型记忆。
- API DTO 与数据库 Entity 分离。
- 时间字段统一使用 `DATETIME`，应用与数据库时区统一为 `Asia/Shanghai`。
- 主键使用 `BIGINT UNSIGNED AUTO_INCREMENT`；枚举以字符串保存，便于阅读与迁移。
- 生产环境用户数据不做物理级联删除；正式上线前改为逻辑删除或受控归档。

## 2. 当前表结构（V1）

脚本：[database/V1__init_user_and_hiker.sql](../database/V1__init_user_and_hiker.sql)

### 2.1 sys_user

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT UNSIGNED | PK, AUTO_INCREMENT | 主键 |
| username | VARCHAR(50) | NOT NULL, UNIQUE | 用户名，3-50 位字母数字下划线 |
| password_hash | VARCHAR(100) | NOT NULL | BCrypt 哈希 |
| nickname | VARCHAR(50) | NULL | 昵称 |
| avatar | VARCHAR(255) | NULL | 头像地址（暂未使用） |
| email | VARCHAR(100) | NULL, INDEX | 邮箱（暂未使用） |
| phone | VARCHAR(20) | NULL | 手机号（暂未使用） |
| status | TINYINT | NOT NULL DEFAULT 1 | 1 正常，0 禁用 |
| last_login_time | DATETIME | NULL | 最后登录时间 |
| create_time | DATETIME | NOT NULL | 创建时间 |
| update_time | DATETIME | NOT NULL | 更新时间 |

### 2.2 hiker_profile

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT UNSIGNED | PK | 主键 |
| user_id | BIGINT UNSIGNED | NOT NULL, UNIQUE, FK | 关联 sys_user |
| experience_level | VARCHAR(20) | NOT NULL DEFAULT BEGINNER | 户外经验 |
| fitness_level | VARCHAR(20) | NOT NULL DEFAULT MEDIUM | 体能自评 |
| adventure_style | VARCHAR(20) | NULL | 冒险风格 |
| personality | VARCHAR(50) | NULL | 性格标签 |
| preferences | JSON | NULL | 扩展偏好（暂未暴露接口） |
| profile_completed | TINYINT(1) | NOT NULL DEFAULT 0 | 档案是否完成 |
| create_time | DATETIME | NOT NULL | 创建时间 |
| update_time | DATETIME | NOT NULL | 更新时间 |

### 2.3 sys_login_log

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT UNSIGNED | PK | 主键 |
| user_id | BIGINT UNSIGNED | NULL, INDEX | 用户不存在时为空 |
| username | VARCHAR(50) | NOT NULL | 登录输入的用户名 |
| login_ip | VARCHAR(64) | NULL | 客户端 IP |
| login_status | TINYINT | NOT NULL | 1 成功，0 失败 |
| failure_reason | VARCHAR(255) | NULL | 失败原因 |
| create_time | DATETIME | NOT NULL | 记录时间 |

## 3. 受控枚举字典

| 枚举 | 取值 | 说明 |
|---|---|---|
| ExperienceLevel | BEGINNER / INTERMEDIATE / ADVANCED / EXPERT | 户外经验 |
| FitnessLevel | LOW / MEDIUM / HIGH | 体能自评（注意不是 NORMAL） |
| AdventureStyle | RELAXED / BALANCED / CHALLENGING | 冒险风格 |
| AdventureStatus | ACTIVE / PAUSED / COMPLETED / ABORTED | 旅程状态 |
| AdventureActionType | MOVE / REST / DRINK / EAT / EXPLORE / OBSERVE | 行动类型 |
| MissionObjectiveType | REACH_END / EXPLORE_COUNT | 主线任务目标类型 |
| EventTriggerType | ARRIVE / EXPLORE | 事件触发类型 |

新增枚举值必须同步：Java enum、数据库注释、前端选项、文档与测试。

## 4. Sprint 2 表结构（V2，已执行）

### 4.1 gear_item（装备字典）

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT UNSIGNED | PK | 主键 |
| code | VARCHAR(50) | NOT NULL, UNIQUE | 稳定编码，如 `rain_jacket` |
| name | VARCHAR(100) | NOT NULL | 展示名称 |
| category | VARCHAR(30) | NOT NULL | CLOTHING/FOOTWEAR/SAFETY/FOOD/WATER/TOOL/OTHER |
| description | VARCHAR(500) | NULL | 用途说明 |
| required_default | TINYINT(1) | NOT NULL DEFAULT 0 | 是否默认必需 |
| weight_grams | INT | NULL | 参考重量 |
| sort_order | INT | NOT NULL DEFAULT 0 | 展示顺序 |
| status | TINYINT | NOT NULL DEFAULT 1 | 1 上架，0 停用 |
| create_time / update_time | DATETIME | NOT NULL | 时间 |

### 4.2 hiker_gear（用户装备准备状态）

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT UNSIGNED | PK | 主键 |
| user_id | BIGINT UNSIGNED | NOT NULL | 用户 |
| gear_item_id | BIGINT UNSIGNED | NOT NULL | 装备 |
| prepared | TINYINT(1) | NOT NULL DEFAULT 0 | 是否已准备 |
| note | VARCHAR(255) | NULL | 备注 |
| create_time / update_time | DATETIME | NOT NULL | 时间 |

约束：`UNIQUE(user_id, gear_item_id)`，`INDEX(user_id, prepared)`。

### 4.3 初始化数据

V2 已执行（2026-11-27）：内置 10 项海子沟装备，其中 7 项必需（登山鞋、冲锋衣、保暖层、头灯、急救包、饮用水、能量食品），3 项可选（登山杖、离线地图、防晒用品）。必需项由 `required_default` 标识；后续内容调整用新版本脚本（V7+），不直接改 V2。

## 5. Sprint 3 表结构（V3，已执行）

脚本：[database/V3__adventure_engine.sql](../database/V3__adventure_engine.sql)

### 5.1 adventure_scene（场景）

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT UNSIGNED | PK | 主键 |
| code | VARCHAR(50) | UNIQUE | 如 `haizigou` |
| name | VARCHAR(100) | NOT NULL | 场景名 |
| description | TEXT | NULL | 场景介绍 |
| difficulty | VARCHAR(20) | NOT NULL | EASY/MEDIUM/HARD |
| status | TINYINT | NOT NULL DEFAULT 1 | 是否开放 |
| create_time / update_time | DATETIME | NOT NULL | 时间 |

### 5.2 adventure_location（地点）

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT UNSIGNED | PK | 主键 |
| scene_id | BIGINT UNSIGNED | NOT NULL | 场景 |
| code | VARCHAR(50) | NOT NULL | 场景内唯一编码 |
| name | VARCHAR(100) | NOT NULL | 地点名 |
| description | TEXT | NULL | 叙事文本（静态） |
| altitude_m | INT | NULL | 设定海拔（虚拟数据需标注） |
| is_start / is_end | TINYINT(1) | NOT NULL DEFAULT 0 | 起终点 |
| sort_order | INT | NOT NULL DEFAULT 0 | 顺序 |
| status | TINYINT | NOT NULL DEFAULT 1 | 是否启用 |

约束：`UNIQUE(scene_id, code)`。

### 5.3 adventure_location_link（地点连接）

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT UNSIGNED | PK | 主键 |
| scene_id | BIGINT UNSIGNED | NOT NULL | 场景 |
| from_location_id | BIGINT UNSIGNED | NOT NULL | 起点 |
| to_location_id | BIGINT UNSIGNED | NOT NULL | 终点 |
| distance_m | INT | NOT NULL | 虚拟距离 |
| duration_min | INT | NOT NULL | 基础耗时 |
| energy_cost | INT | NOT NULL | 基础体力消耗 |
| difficulty | VARCHAR(20) | NOT NULL | EASY/MEDIUM/HARD |
| status | TINYINT | NOT NULL DEFAULT 1 | 是否可通行 |

约束：`UNIQUE(scene_id, from_location_id, to_location_id)`。

### 5.4 adventure_instance（旅程实例）

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT UNSIGNED | PK | 主键 |
| user_id | BIGINT UNSIGNED | NOT NULL, INDEX | 用户 |
| scene_id | BIGINT UNSIGNED | NOT NULL | 场景 |
| status | VARCHAR(20) | NOT NULL | ACTIVE/PAUSED/COMPLETED/ABORTED |
| current_location_id | BIGINT UNSIGNED | NOT NULL | 当前地点 |
| active_token | VARCHAR(80) | NULL, UNIQUE | 活动中为 `user:{userId}:scene:{sceneId}`，结束后置 NULL |
| started_at | DATETIME | NOT NULL | 开始时间 |
| ended_at | DATETIME | NULL | 结束时间 |
| end_reason | VARCHAR(255) | NULL | 结束原因 |
| version | INT | NOT NULL DEFAULT 0 | 乐观锁 |
| create_time / update_time | DATETIME | NOT NULL | 时间 |

`active_token` 利用 MySQL 唯一索引允许多个 NULL 的特性，保证同一用户同一场景最多一个活动旅程。

### 5.5 adventure_player_state（玩家状态）

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT UNSIGNED | PK | 主键 |
| instance_id | BIGINT UNSIGNED | NOT NULL, UNIQUE | 旅程 |
| energy | INT | NOT NULL | 0-100 |
| max_energy | INT | NOT NULL DEFAULT 100 | 上限 |
| time_remaining_min | INT | NOT NULL | 剩余虚拟时间，>=0 |
| water_units | INT | NOT NULL DEFAULT 0 | 饮水份数 |
| food_units | INT | NOT NULL DEFAULT 0 | 食物份数 |
| version | INT | NOT NULL DEFAULT 0 | 乐观锁 |
| update_time | DATETIME | NOT NULL | 更新时间 |

### 5.6 adventure_action_log（行动日志，追加写）

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT UNSIGNED | PK | 主键 |
| instance_id | BIGINT UNSIGNED | NOT NULL, INDEX | 旅程 |
| request_id | VARCHAR(64) | NOT NULL | 客户端幂等键 |
| action_type | VARCHAR(20) | NOT NULL | 行动类型 |
| from_location_id / to_location_id | BIGINT UNSIGNED | NULL | 移动前后地点 |
| energy_delta / time_delta / water_delta / food_delta | INT | NOT NULL | 结算变化 |
| state_version_before / state_version_after | INT | NOT NULL | 并发审计 |
| result_summary | VARCHAR(500) | NULL | 结果摘要 |
| create_time | DATETIME | NOT NULL | 时间 |

约束：`UNIQUE(instance_id, request_id)`；只追加不更新。

### 5.7 adventure_inventory（旅程物资，可选）

跨旅程可变物品（如拾取物、任务道具）。水/食物份数保留在 `adventure_player_state`，避免双写。

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT UNSIGNED | PK | 主键 |
| instance_id | BIGINT UNSIGNED | NOT NULL | 旅程 |
| item_code | VARCHAR(50) | NOT NULL | 物品编码 |
| item_name | VARCHAR(100) | NOT NULL | 名称 |
| quantity | INT | NOT NULL DEFAULT 0 | 数量 |
| update_time | DATETIME | NOT NULL | 更新时间 |

约束：`UNIQUE(instance_id, item_code)`。

### 5.8 初始化数据（已执行）

V3 已执行（2026-11-27），可重复执行：

- 场景 1 个：`haizigou`（四姑娘山 · 海子沟，MEDIUM）。
- 地点 7 个：沟口（起点）、锅庄坪、朝山坪、打尖包、大海子、花海子、犀牛海（终点）；海拔 3200-4300 m 均为游戏设定。
- 连接 12 条：相邻地点往返各一条单向记录，耗时 30-60 分钟、基础体力 8-15。

种子调整请新增 V4+ 脚本，不直接修改 V3。

### 5.9 adventure_save（阶段快照，暂缓）

只有在需要“回滚到某一步”或分享快照时再引入 `state_json` 快照表；普通存档由实例 + 玩家状态 + 行动日志构成，不预先过度设计。

## 6. Sprint 4 表结构（V4，已执行）

脚本：[database/V4__mission_event_npc.sql](../database/V4__mission_event_npc.sql)

### 6.1 adventure_mission（主线任务定义）

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT UNSIGNED | PK | 主键 |
| scene_id | BIGINT UNSIGNED | NOT NULL, FK | 场景 |
| code | VARCHAR(50) | NOT NULL | 场景内唯一编码 |
| name | VARCHAR(100) | NOT NULL | 任务名 |
| description | VARCHAR(500) | NULL | 游戏化任务说明 |
| objective_type | VARCHAR(30) | NOT NULL | REACH_END / EXPLORE_COUNT |
| objective_value | INT | NOT NULL DEFAULT 1 | 目标值（探索地点数等） |
| reward_text | VARCHAR(255) | NULL | 完成提示文案 |
| sort_order | INT | NOT NULL DEFAULT 0 | 展示顺序 |
| status | TINYINT | NOT NULL DEFAULT 1 | 1 启用，0 停用 |
| create_time / update_time | DATETIME | NOT NULL | 时间 |

约束：`UNIQUE(scene_id, code)`。

### 6.2 adventure_event（地点事件）

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT UNSIGNED | PK | 主键 |
| scene_id | BIGINT UNSIGNED | NOT NULL, FK | 场景 |
| location_id | BIGINT UNSIGNED | NOT NULL, FK | 触发地点 |
| code | VARCHAR(50) | NOT NULL | 场景内唯一编码 |
| title | VARCHAR(100) | NOT NULL | 事件标题 |
| trigger_type | VARCHAR(20) | NOT NULL | ARRIVE / EXPLORE |
| narrative | VARCHAR(800) | NOT NULL | 静态叙事（游戏化文案） |
| safety_note | VARCHAR(255) | NULL | 附加安全提示 |
| sort_order | INT | NOT NULL DEFAULT 0 | 展示顺序 |
| status | TINYINT | NOT NULL DEFAULT 1 | 1 启用，0 停用 |

约束：`UNIQUE(scene_id, code)`，`INDEX(location_id, trigger_type)`。首版条件为结构化字段（地点 + 触发类型），不支持脚本。

### 6.3 adventure_event_record（事件触发记录）

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT UNSIGNED | PK | 主键 |
| instance_id | BIGINT UNSIGNED | NOT NULL, FK | 旅程实例 |
| event_id | BIGINT UNSIGNED | NOT NULL, FK | 事件 |
| triggered_at | DATETIME | NOT NULL | 触发时间 |

约束：`UNIQUE(instance_id, event_id)`，同一实例同一事件只记录一次；`INDEX(instance_id, id)`。只追加不更新。

### 6.4 npc_profile（NPC 静态资料）

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT UNSIGNED | PK | 主键 |
| scene_id | BIGINT UNSIGNED | NOT NULL, FK | 场景 |
| location_id | BIGINT UNSIGNED | NOT NULL, FK | 常驻地点 |
| code | VARCHAR(50) | NOT NULL | 场景内唯一编码 |
| name | VARCHAR(100) | NOT NULL | NPC 名称 |
| role | VARCHAR(50) | NOT NULL | 角色定位 |
| description | VARCHAR(500) | NULL | 静态介绍（游戏设定角色） |
| safety_note | VARCHAR(255) | NULL | 安全提示 |
| sort_order | INT | NOT NULL DEFAULT 0 | 展示顺序 |
| status | TINYINT | NOT NULL DEFAULT 1 | 1 启用，0 停用 |

约束：`UNIQUE(scene_id, code)`，`INDEX(location_id)`。Sprint 4 无 AI 对话，仅静态展示。

### 6.5 初始化数据（已执行）

V4 已执行（2026-11-27），可重复执行：

- 主线任务 2 条：`main_reach_end`（REACH_END，抵达犀牛海 0/1）、`explore_three`（EXPLORE_COUNT，记录三处见闻 0/3）。
- 地点事件 10 条：EXPLORE 7 条（沟口、锅庄坪、朝山坪、打尖包、大海子、花海子、犀牛海）+ ARRIVE 3 条（朝山坪、打尖包、犀牛海）。
- NPC 3 个：沟口「护林员·阿木」、打尖包「牧人·扎西」、犀牛海「旅人·青禾」；均为静态资料，不提供真实路线建议。

### 6.6 后续计划表（Sprint 6+）

- `npc_dialogue_record`：对话记录与安全裁剪（Sprint 6 AI 对话时引入）。

事件与任务的条件/效果结构必须白名单化，不允许在 JSON 中写入可执行脚本。

## 7. Sprint 5 表结构（V5，已执行）

脚本：[database/V5__ai_call_log.sql](../database/V5__ai_call_log.sql)

### 7.1 ai_call_log（AI 调用日志，追加写）

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT UNSIGNED | PK | 主键 |
| user_id | BIGINT UNSIGNED | NOT NULL, FK | 用户 |
| instance_id | BIGINT UNSIGNED | NULL | 关联旅程实例 |
| capability | VARCHAR(30) | NOT NULL | LEADER_CHAT / GEAR_ADVICE / JOURNEY_SUMMARY（Sprint 6 流式领队复用 LEADER_CHAT） |
| model | VARCHAR(100) | NOT NULL | 模型名；未配置时为 `inactive` |
| duration_ms | INT | NOT NULL | 调用耗时（毫秒） |
| prompt_chars / reply_chars | INT | NULL | 输入/输出字符数，不保存原文 |
| prompt_tokens / completion_tokens | INT | NULL | 供应商返回时记录 |
| status | VARCHAR(20) | NOT NULL | SUCCESS / DEGRADED / FAILED |
| error_summary | VARCHAR(255) | NULL | 脱敏错误摘要 |
| create_time | DATETIME | NOT NULL | 记录时间 |

约束：`INDEX(user_id, id)`、`INDEX(capability, create_time)`，`FK(user_id) → sys_user(id)`。只追加不更新；每次 AI 调用（含降级）写一行，不保存对话原文、令牌与密钥。

## 8. 路线相册表结构（V6，已执行）

脚本：[database/V6__adventure_location_gallery.sql](../database/V6__adventure_location_gallery.sql)

### 8.1 adventure_location_photo（地点相册）

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGINT UNSIGNED | PK | 主键 |
| location_id | BIGINT UNSIGNED | NOT NULL, FK | 关联 `adventure_location` |
| image_url | VARCHAR(255) | NOT NULL | 前端静态图片路径 |
| motion_url | VARCHAR(255) | NULL | 可选 MP4 动态影像路径 |
| caption | VARCHAR(100) | NULL | 相册短标题 |
| alt_text | VARCHAR(200) | NULL | 无障碍描述 |
| sort_order | INT | NOT NULL DEFAULT 0 | 节点内展示顺序 |
| status | TINYINT | NOT NULL DEFAULT 1 | 1 启用，0 停用 |
| create_time | DATETIME | NOT NULL | 创建时间 |

约束：`UNIQUE(location_id, sort_order)`、`INDEX(location_id)`；删除地点受限，避免孤儿相册。

### 8.2 V6 种子与内容边界

- 海子沟 7 个节点共 20 张 WebP：6 个节点各 3 张、终点 2 张。
- 10 张图片配置 MP4 动图路径。
- 图片文件位于 `trailmate-web/public/scenes/haizigou/`，数据库只保存相对 URL。
- 图片为本地练习用游戏意境参考，来源说明见 [12-route-gallery-assets.md](12-route-gallery-assets.md)，不得描述为实际地点实时画面。

## 9. 数据库迁移流程

1. 在 `database/` 新建 `Vn__short_description.sql`，包含变更与必要注释。
2. 本地执行：`mysql -uroot -p --default-character-set=utf8mb4 -e "source database/Vn__xxx.sql"`（PowerShell 不支持 `<` 重定向）。
3. 验证表结构与索引；更新本文档和 `database/README.md` 的版本记录。
4. 已执行脚本不再修改；修复走新版本脚本。
5. 测试环境与开发环境使用独立数据库，不共享测试数据。

## 10. 关键设计约束

- `username`、`hiker_profile.user_id` 建唯一索引。
- 高频查询字段建索引，不做无依据的全列索引。
- 行动日志追加写入，便于复盘与总结。
- 关键状态更新使用 `version` 乐观锁，冲突返回 409。
- 数值字段在 Java 规则层定义范围与边界；数据库不替代业务校验。
- 不信任客户端提交的体力、时间、物资最终值。
- 路线节点是否点亮由实例当前地点与行动日志计算；图片表不保存用户进度。
