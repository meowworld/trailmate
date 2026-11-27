# 数据库脚本

TrailMate 不使用 Flyway。所有结构变更以版本化 SQL 放在本目录，由开发者手动执行。

## 执行方式

```powershell
mysql -uroot -p --default-character-set=utf8mb4 -e "source database/V1__init_user_and_hiker.sql"
```

PowerShell 不支持 `<` 输入重定向；在 cmd.exe 中也可用 `mysql -uroot -p < database\V1__init_user_and_hiker.sql`。

脚本以 `USE trailmate;` 切换数据库；首次执行会创建数据库（`CREATE DATABASE IF NOT EXISTS`）。

## 版本记录

| 脚本 | 内容 | 状态 |
|---|---|---|
| `V1__init_user_and_hiker.sql` | `sys_user`、`hiker_profile`、`sys_login_log` | 已执行（2026-11-27） |
| `V2__gear_and_preparation.sql` | `gear_item`、`hiker_gear` + 10 项种子装备（7 项必需） | 已执行（2026-11-27） |
| `V3__adventure_engine.sql` | 冒险引擎 7 张表 + 海子沟种子（1 场景、7 地点、12 条单向连接） | 已执行（2026-11-27） |
| `V4__mission_event_npc.sql` | 任务/事件/NPC 4 张表 + 海子沟种子（2 任务、10 事件、3 NPC） | 已执行（2026-11-27） |
| `V5__ai_call_log.sql` | `ai_call_log`（AI 调用脱敏元数据，含降级/失败） | 已执行（2026-11-27） |
| `V6__adventure_location_gallery.sql` | `adventure_location_photo` + 海子沟 7 节点 20 张相册种子 | 已执行（2026-11-27） |

## 规则

- 已执行脚本不可修改；修复或变更新增 `V7__...` 等脚本。
- 文件名格式：`Vn__short_description.sql`（双下划线）。
- 新增表/字段必须同步更新 `docs/05-database-design.md`。
- 脚本应尽量可重复执行：`CREATE TABLE IF NOT EXISTS`，种子数据使用幂等写入。
- 测试环境与开发环境使用独立数据库。
- 不在脚本中写入真实密码、密钥或个人信息。
