-- =============================================================
-- TrailMate V4：任务、事件与 NPC（海子沟主线收束）
-- 执行方式（手动，PowerShell）：
--   mysql -uroot -p --default-character-set=utf8mb4 -e "source database/V4__mission_event_npc.sql"
-- 注意：已执行脚本不可直接修改，结构或种子变更请新增 V5+ 脚本。
-- =============================================================

USE trailmate;

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS adventure_mission (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    scene_id        BIGINT UNSIGNED NOT NULL COMMENT '场景 ID',
    code            VARCHAR(50)     NOT NULL COMMENT '场景内唯一编码',
    name            VARCHAR(100)    NOT NULL COMMENT '任务名称',
    description     VARCHAR(500)             DEFAULT NULL COMMENT '任务描述（游戏化文案）',
    objective_type  VARCHAR(30)     NOT NULL COMMENT 'REACH_END/EXPLORE_COUNT',
    objective_value INT             NOT NULL DEFAULT 1 COMMENT '目标值：探索数量等',
    reward_text     VARCHAR(255)             DEFAULT NULL COMMENT '完成提示文案',
    sort_order      INT             NOT NULL DEFAULT 0 COMMENT '展示顺序',
    status          TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1 启用，0 停用',
    create_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_adventure_mission_scene_code (scene_id, code),
    CONSTRAINT fk_adventure_mission_scene FOREIGN KEY (scene_id) REFERENCES adventure_scene (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '冒险主线任务定义';

CREATE TABLE IF NOT EXISTS adventure_event (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    scene_id     BIGINT UNSIGNED NOT NULL COMMENT '场景 ID',
    location_id  BIGINT UNSIGNED NOT NULL COMMENT '触发地点 ID',
    code         VARCHAR(50)     NOT NULL COMMENT '场景内唯一编码',
    title        VARCHAR(100)    NOT NULL COMMENT '事件标题',
    trigger_type VARCHAR(20)     NOT NULL COMMENT 'ARRIVE/EXPLORE',
    narrative    VARCHAR(800)    NOT NULL COMMENT '事件叙事（静态文案，游戏化设定）',
    safety_note  VARCHAR(255)             DEFAULT NULL COMMENT '附加安全提示',
    sort_order   INT             NOT NULL DEFAULT 0 COMMENT '展示顺序',
    status       TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1 启用，0 停用',
    PRIMARY KEY (id),
    UNIQUE KEY uk_adventure_event_scene_code (scene_id, code),
    KEY idx_adventure_event_location (location_id, trigger_type),
    CONSTRAINT fk_adventure_event_scene FOREIGN KEY (scene_id) REFERENCES adventure_scene (id),
    CONSTRAINT fk_adventure_event_location FOREIGN KEY (location_id) REFERENCES adventure_location (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '冒险地点事件（首版为结构化字段，不支持脚本）';

CREATE TABLE IF NOT EXISTS adventure_event_record (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    instance_id  BIGINT UNSIGNED NOT NULL COMMENT '旅程实例 ID',
    event_id     BIGINT UNSIGNED NOT NULL COMMENT '事件 ID',
    triggered_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '触发时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_adventure_event_record_instance_event (instance_id, event_id),
    KEY idx_adventure_event_record_instance (instance_id, id),
    CONSTRAINT fk_adventure_event_record_instance FOREIGN KEY (instance_id) REFERENCES adventure_instance (id),
    CONSTRAINT fk_adventure_event_record_event FOREIGN KEY (event_id) REFERENCES adventure_event (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '事件触发记录（同一实例同一事件仅一次）';

CREATE TABLE IF NOT EXISTS npc_profile (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    scene_id    BIGINT UNSIGNED NOT NULL COMMENT '场景 ID',
    location_id BIGINT UNSIGNED NOT NULL COMMENT '所在地点 ID',
    code        VARCHAR(50)     NOT NULL COMMENT '场景内唯一编码',
    name        VARCHAR(100)    NOT NULL COMMENT 'NPC 名称',
    role        VARCHAR(50)     NOT NULL COMMENT '角色定位',
    description VARCHAR(500)             DEFAULT NULL COMMENT '静态介绍（游戏设定角色）',
    safety_note VARCHAR(255)             DEFAULT NULL COMMENT '安全提示',
    sort_order  INT             NOT NULL DEFAULT 0 COMMENT '展示顺序',
    status      TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1 启用，0 停用',
    PRIMARY KEY (id),
    UNIQUE KEY uk_npc_profile_scene_code (scene_id, code),
    KEY idx_npc_profile_location (location_id),
    CONSTRAINT fk_npc_profile_scene FOREIGN KEY (scene_id) REFERENCES adventure_scene (id),
    CONSTRAINT fk_npc_profile_location FOREIGN KEY (location_id) REFERENCES adventure_location (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'NPC 静态资料（Sprint 4 无 AI 对话）';

-- -------------------------------------------------------------
-- 种子数据：海子沟主线任务
-- -------------------------------------------------------------
INSERT INTO adventure_mission
    (scene_id, code, name, description, objective_type, objective_value, reward_text, sort_order, status)
SELECT s.id, 'main_reach_end', '抵达犀牛海',
       '从沟口出发，沿开放路线向上，最终安全抵达犀牛海。',
       'REACH_END', 1, '海子沟主线完成：你走到了旅程的终点。', 10, 1
FROM adventure_scene s WHERE s.code = 'haizigou'
ON DUPLICATE KEY UPDATE
    name            = '抵达犀牛海',
    description     = '从沟口出发，沿开放路线向上，最终安全抵达犀牛海。',
    objective_type  = 'REACH_END',
    objective_value = 1,
    reward_text     = '海子沟主线完成：你走到了旅程的终点。',
    sort_order      = 10,
    status          = 1;

INSERT INTO adventure_mission
    (scene_id, code, name, description, objective_type, objective_value, reward_text, sort_order, status)
SELECT s.id, 'explore_three', '记录三处见闻',
       '在任意三个地点完成探索，记录沿途观察到的细节。',
       'EXPLORE_COUNT', 3, '你记录了足够多的山野细节。', 20, 1
FROM adventure_scene s WHERE s.code = 'haizigou'
ON DUPLICATE KEY UPDATE
    name            = '记录三处见闻',
    description     = '在任意三个地点完成探索，记录沿途观察到的细节。',
    objective_type  = 'EXPLORE_COUNT',
    objective_value = 3,
    reward_text     = '你记录了足够多的山野细节。',
    sort_order      = 20,
    status          = 1;

-- -------------------------------------------------------------
-- 种子数据：地点事件（EXPLORE 6 条 + ARRIVE 4 条）
-- 文案均为游戏化设定，不构成真实户外建议。
-- -------------------------------------------------------------
INSERT IGNORE INTO adventure_event
    (scene_id, location_id, code, title, trigger_type, narrative, safety_note, sort_order, status)
SELECT s.id, l.id, 'goukou_notice', '栈道旁的告示', 'EXPLORE',
       '木栈道入口立着一块提示牌：山区天气多变，请沿开放路线行走，并把返程时间告诉同行者。你把它记在心里。（游戏化文案，现实请以景区公告为准。）',
       NULL, 10, 1
FROM adventure_scene s
JOIN adventure_location l ON l.scene_id = s.id AND l.code = 'goukou'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_event
    (scene_id, location_id, code, title, trigger_type, narrative, safety_note, sort_order, status)
SELECT s.id, l.id, 'guozhuangping_wind', '经幡与风', 'EXPLORE',
       '风从草甸尽头吹来，经幡发出细碎的声响。你放慢呼吸，发现脚下的路比想象中更稳。（游戏设定）',
       NULL, 20, 1
FROM adventure_scene s
JOIN adventure_location l ON l.scene_id = s.id AND l.code = 'guozhuangping'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_event
    (scene_id, location_id, code, title, trigger_type, narrative, safety_note, sort_order, status)
SELECT s.id, l.id, 'chaoshanping_ridge', '雪峰轮廓', 'EXPLORE',
       '云层短暂散开，远处的雪峰露出一线轮廓。你意识到自己只是山野的访客，保持敬畏比赶路更重要。（游戏设定）',
       NULL, 30, 1
FROM adventure_scene s
JOIN adventure_location l ON l.scene_id = s.id AND l.code = 'chaoshanping'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_event
    (scene_id, location_id, code, title, trigger_type, narrative, safety_note, sort_order, status)
SELECT s.id, l.id, 'chaoshanping_platform', '观景台', 'ARRIVE',
       '你登上朝山坪的观景台，视野忽然开阔。游戏设定中，在此停留会获得片刻平静。',
       NULL, 35, 1
FROM adventure_scene s
JOIN adventure_location l ON l.scene_id = s.id AND l.code = 'chaoshanping'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_event
    (scene_id, location_id, code, title, trigger_type, narrative, safety_note, sort_order, status)
SELECT s.id, l.id, 'dajianbao_forest', '林线交界', 'EXPLORE',
       '身后的树林逐渐变矮，脚下变成高山草甸。你在石头上坐下，翻看记录，确认自己还有足够的返回时间。（游戏设定）',
       NULL, 40, 1
FROM adventure_scene s
JOIN adventure_location l ON l.scene_id = s.id AND l.code = 'dajianbao'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_event
    (scene_id, location_id, code, title, trigger_type, narrative, safety_note, sort_order, status)
SELECT s.id, l.id, 'dajianbao_arrive', '中途节点', 'ARRIVE',
       '你抵达打尖包，这里是林线与草甸的交界。游戏内可以作为补给节点；现实中请按自己的体力安排休息。',
       NULL, 45, 1
FROM adventure_scene s
JOIN adventure_location l ON l.scene_id = s.id AND l.code = 'dajianbao'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_event
    (scene_id, location_id, code, title, trigger_type, narrative, safety_note, sort_order, status)
SELECT s.id, l.id, 'dahaizi_lake', '湖面云影', 'EXPLORE',
       '湖面映着缓慢移动的云。你没有靠近湿滑的湖岸，只站在安全的位置看了一会儿。（游戏设定；现实请勿靠近危险水岸。）',
       '现实出行请与湖岸、水边保持安全距离。', 50, 1
FROM adventure_scene s
JOIN adventure_location l ON l.scene_id = s.id AND l.code = 'dahaizi'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_event
    (scene_id, location_id, code, title, trigger_type, narrative, safety_note, sort_order, status)
SELECT s.id, l.id, 'huahaizi_meadow', '野花与时间', 'EXPLORE',
       '夏季的高山草甸上散着细小的野花。你没有采摘，只是记下颜色和位置，并抬头确认了一次天色。（游戏设定）',
       NULL, 60, 1
FROM adventure_scene s
JOIN adventure_location l ON l.scene_id = s.id AND l.code = 'huahaizi'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_event
    (scene_id, location_id, code, title, trigger_type, narrative, safety_note, sort_order, status)
SELECT s.id, l.id, 'xiniuhai_shore', '终点湖湾', 'EXPLORE',
       '犀牛海的水色比想象中更深。你沿着安全的位置走了一小圈，把最后一段见闻写进记录。（游戏设定）',
       '现实出行请遵循景区管理要求，不进入未开放区域。', 70, 1
FROM adventure_scene s
JOIN adventure_location l ON l.scene_id = s.id AND l.code = 'xiniuhai'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_event
    (scene_id, location_id, code, title, trigger_type, narrative, safety_note, sort_order, status)
SELECT s.id, l.id, 'xiniuhai_arrive', '抵达犀牛海', 'ARRIVE',
       '你抵达犀牛海。游戏中的主线在此收束，但现实中的返程才刚开始：请确认体力、时间与天气，按原路安全返回。',
       '完成体验后请按安全路线返程，不因游戏进度忽略现实风险。', 75, 1
FROM adventure_scene s
JOIN adventure_location l ON l.scene_id = s.id AND l.code = 'xiniuhai'
WHERE s.code = 'haizigou';

-- -------------------------------------------------------------
-- 种子数据：NPC 静态资料（Sprint 4 无 AI 对话）
-- -------------------------------------------------------------
INSERT IGNORE INTO npc_profile
    (scene_id, location_id, code, name, role, description, safety_note, sort_order, status)
SELECT s.id, l.id, 'npc_ranger_amu', '护林员·阿木', '安全引导',
       '在沟口核对装备、提醒天气变化的护林员。他的话不多，但总会提醒你把返程时间记在心里。（游戏设定角色）',
       'NPC 为游戏角色；现实出行请以景区公告与现场管理为准。', 10, 1
FROM adventure_scene s
JOIN adventure_location l ON l.scene_id = s.id AND l.code = 'goukou'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO npc_profile
    (scene_id, location_id, code, name, role, description, safety_note, sort_order, status)
SELECT s.id, l.id, 'npc_herder_zhaxi', '牧人·扎西', '山野向导',
       '常年在林线附近放牧的牧人，熟悉山里的风和云。他愿意分享故事，但不提供真实路线建议。（游戏设定角色）',
       'NPC 不提供真实路线指导；现实请依赖官方信息与专业人员。', 20, 1
FROM adventure_scene s
JOIN adventure_location l ON l.scene_id = s.id AND l.code = 'dajianbao'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO npc_profile
    (scene_id, location_id, code, name, role, description, safety_note, sort_order, status)
SELECT s.id, l.id, 'npc_wanderer_qinghe', '旅人·青禾', '同路旅人',
       '在犀牛海边记录风景的旅人。她相信慢一点也能抵达，重要的是平安回去。（游戏设定角色）',
       NULL, 30, 1
FROM adventure_scene s
JOIN adventure_location l ON l.scene_id = s.id AND l.code = 'xiniuhai'
WHERE s.code = 'haizigou';
