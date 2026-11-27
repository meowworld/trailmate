-- =============================================================
-- TrailMate V3：冒险引擎（场景 / 地点 / 旅程 / 行动日志）
-- 执行方式（手动，PowerShell）：
--   mysql -uroot -p --default-character-set=utf8mb4 -e "source database/V3__adventure_engine.sql"
-- 注意：已执行脚本不可直接修改，结构或种子变更请新增 V4+ 脚本。
-- =============================================================

USE trailmate;

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS adventure_scene (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    code        VARCHAR(50)     NOT NULL COMMENT '稳定编码，如 haizigou',
    name        VARCHAR(100)    NOT NULL COMMENT '场景名称',
    description TEXT                     DEFAULT NULL COMMENT '场景介绍（虚拟化体验，非实时信息）',
    difficulty  VARCHAR(20)     NOT NULL COMMENT 'EASY/MEDIUM/HARD',
    status      TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1 开放，0 下线',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_adventure_scene_code (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '冒险场景';

CREATE TABLE IF NOT EXISTS adventure_location (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    scene_id    BIGINT UNSIGNED NOT NULL COMMENT '场景 ID',
    code        VARCHAR(50)     NOT NULL COMMENT '场景内唯一编码',
    name        VARCHAR(100)    NOT NULL COMMENT '地点名称',
    description TEXT                     DEFAULT NULL COMMENT '静态叙事文本',
    altitude_m  INT                      DEFAULT NULL COMMENT '游戏设定海拔（米），非实时数据',
    is_start    TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否起点',
    is_end      TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否终点',
    sort_order  INT             NOT NULL DEFAULT 0 COMMENT '展示顺序',
    status      TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1 启用，0 停用',
    PRIMARY KEY (id),
    UNIQUE KEY uk_adventure_location_scene_code (scene_id, code),
    KEY idx_adventure_location_scene_sort (scene_id, sort_order),
    CONSTRAINT fk_adventure_location_scene FOREIGN KEY (scene_id) REFERENCES adventure_scene (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '冒险地点';

CREATE TABLE IF NOT EXISTS adventure_location_link (
    id               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    scene_id         BIGINT UNSIGNED NOT NULL COMMENT '场景 ID',
    from_location_id BIGINT UNSIGNED NOT NULL COMMENT '起点地点 ID',
    to_location_id   BIGINT UNSIGNED NOT NULL COMMENT '终点地点 ID',
    distance_m       INT             NOT NULL COMMENT '游戏设定距离（米）',
    duration_min     INT             NOT NULL COMMENT '基础耗时（分钟）',
    energy_cost      INT             NOT NULL COMMENT '基础体力消耗',
    difficulty       VARCHAR(20)     NOT NULL COMMENT 'EASY/MEDIUM/HARD',
    status           TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1 可通行，0 关闭',
    PRIMARY KEY (id),
    UNIQUE KEY uk_adventure_link_direction (scene_id, from_location_id, to_location_id),
    KEY idx_adventure_link_from (from_location_id),
    CONSTRAINT fk_adventure_link_scene FOREIGN KEY (scene_id) REFERENCES adventure_scene (id),
    CONSTRAINT fk_adventure_link_from FOREIGN KEY (from_location_id) REFERENCES adventure_location (id),
    CONSTRAINT fk_adventure_link_to FOREIGN KEY (to_location_id) REFERENCES adventure_location (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '地点连接（单向，往返需两条记录）';

CREATE TABLE IF NOT EXISTS adventure_instance (
    id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id             BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    scene_id            BIGINT UNSIGNED NOT NULL COMMENT '场景 ID',
    status              VARCHAR(20)     NOT NULL COMMENT 'ACTIVE/PAUSED/COMPLETED/ABORTED',
    current_location_id BIGINT UNSIGNED NOT NULL COMMENT '当前地点 ID',
    active_token        VARCHAR(80)              DEFAULT NULL COMMENT '活动中为 user:{userId}:scene:{sceneId}，结束后置 NULL',
    started_at          DATETIME        NOT NULL COMMENT '开始时间',
    ended_at            DATETIME                 DEFAULT NULL COMMENT '结束时间',
    end_reason          VARCHAR(255)             DEFAULT NULL COMMENT '结束原因',
    version             INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_adventure_instance_active_token (active_token),
    KEY idx_adventure_instance_user_status (user_id, status),
    KEY idx_adventure_instance_scene (scene_id),
    CONSTRAINT fk_adventure_instance_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_adventure_instance_scene FOREIGN KEY (scene_id) REFERENCES adventure_scene (id),
    CONSTRAINT fk_adventure_instance_location FOREIGN KEY (current_location_id) REFERENCES adventure_location (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '旅程实例';

CREATE TABLE IF NOT EXISTS adventure_player_state (
    id                 BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    instance_id        BIGINT UNSIGNED NOT NULL COMMENT '旅程实例 ID',
    energy             INT             NOT NULL COMMENT '体力 0-100',
    max_energy         INT             NOT NULL DEFAULT 100 COMMENT '体力上限',
    time_remaining_min INT             NOT NULL COMMENT '剩余虚拟时间（分钟），>=0',
    water_units        INT             NOT NULL DEFAULT 0 COMMENT '饮水份数',
    food_units         INT             NOT NULL DEFAULT 0 COMMENT '食物份数',
    version            INT             NOT NULL DEFAULT 0 COMMENT '状态版本（随行动递增）',
    update_time        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_adventure_player_state_instance (instance_id),
    CONSTRAINT fk_adventure_player_state_instance FOREIGN KEY (instance_id) REFERENCES adventure_instance (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '玩家游戏状态';

CREATE TABLE IF NOT EXISTS adventure_action_log (
    id                   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    instance_id          BIGINT UNSIGNED NOT NULL COMMENT '旅程实例 ID',
    request_id           VARCHAR(64)     NOT NULL COMMENT '客户端幂等键',
    action_type          VARCHAR(20)     NOT NULL COMMENT 'MOVE/REST/DRINK/EAT/EXPLORE/OBSERVE',
    from_location_id     BIGINT UNSIGNED          DEFAULT NULL COMMENT '移动前地点',
    to_location_id       BIGINT UNSIGNED          DEFAULT NULL COMMENT '移动后地点',
    energy_delta         INT             NOT NULL COMMENT '体力结算变化',
    time_delta           INT             NOT NULL COMMENT '时间结算变化（分钟）',
    water_delta          INT             NOT NULL COMMENT '饮水结算变化',
    food_delta           INT             NOT NULL COMMENT '食物结算变化',
    state_version_before INT             NOT NULL COMMENT '结算前实例版本',
    state_version_after  INT             NOT NULL COMMENT '结算后实例版本',
    result_summary       VARCHAR(500)             DEFAULT NULL COMMENT '结果摘要',
    create_time          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_adventure_action_request (instance_id, request_id),
    KEY idx_adventure_action_instance_time (instance_id, id),
    CONSTRAINT fk_adventure_action_instance FOREIGN KEY (instance_id) REFERENCES adventure_instance (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '行动日志（只追加）';

CREATE TABLE IF NOT EXISTS adventure_inventory (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    instance_id BIGINT UNSIGNED NOT NULL COMMENT '旅程实例 ID',
    item_code   VARCHAR(50)     NOT NULL COMMENT '物品编码',
    item_name   VARCHAR(100)    NOT NULL COMMENT '物品名称',
    quantity    INT             NOT NULL DEFAULT 0 COMMENT '数量',
    update_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_adventure_inventory_instance_item (instance_id, item_code),
    CONSTRAINT fk_adventure_inventory_instance FOREIGN KEY (instance_id) REFERENCES adventure_instance (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '旅程物资（水/食物仍以玩家状态为准）';

-- -------------------------------------------------------------
-- 种子数据：海子沟主线（虚拟化体验，非实时景区信息）
-- 可重复执行；种子内容调整请新增 V4+ 脚本。
-- -------------------------------------------------------------
INSERT INTO adventure_scene (code, name, description, difficulty, status)
VALUES ('haizigou', '四姑娘山 · 海子沟',
        '从沟口出发，经锅庄坪、朝山坪、打尖包、大海子与花海子，最终抵达犀牛海的高山徒步游戏化体验。场景中的路程、海拔与耗时均为游戏设定，非实时景区信息。',
        'MEDIUM', 1)
AS new
ON DUPLICATE KEY UPDATE
    name        = new.name,
    description = new.description,
    difficulty  = new.difficulty,
    status      = new.status;

INSERT IGNORE INTO adventure_location
    (scene_id, code, name, description, altitude_m, is_start, is_end, sort_order, status)
SELECT s.id, 'goukou', '沟口',
       '旅程起点。木栈道沿溪而上，两侧是低矮灌丛；出发前请再次确认现实行程与返程时间。本场景数值为游戏设定。',
       3200, 1, 0, 10, 1
FROM adventure_scene s WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_location
    (scene_id, code, name, description, altitude_m, is_start, is_end, sort_order, status)
SELECT s.id, 'guozhuangping', '锅庄坪',
       '草甸缓坡，经幡在风中作响。适合放慢脚步、调整呼吸，观察远处山脊线。',
       3400, 0, 0, 20, 1
FROM adventure_scene s WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_location
    (scene_id, code, name, description, altitude_m, is_start, is_end, sort_order, status)
SELECT s.id, 'chaoshanping', '朝山坪',
       '视野开阔的观景台，可远眺雪峰轮廓。游戏设定中，在此停留会获得片刻平静。',
       3600, 0, 0, 30, 1
FROM adventure_scene s WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_location
    (scene_id, code, name, description, altitude_m, is_start, is_end, sort_order, status)
SELECT s.id, 'dajianbao', '打尖包',
       '林线与高山草甸的交界，是中途补给与短暂休整的节点。请根据现实体力合理安排休息。',
       3800, 0, 0, 40, 1
FROM adventure_scene s WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_location
    (scene_id, code, name, description, altitude_m, is_start, is_end, sort_order, status)
SELECT s.id, 'dahaizi', '大海子',
       '高山湖泊，水面倒映云影。现实中请勿靠近湿滑湖岸，游戏内数值不代表真实路况。',
       4000, 0, 0, 50, 1
FROM adventure_scene s WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_location
    (scene_id, code, name, description, altitude_m, is_start, is_end, sort_order, status)
SELECT s.id, 'huahaizi', '花海子',
       '夏季野花铺展的湖畔草甸（游戏化描述）。从这里开始最后一段上升，请留意时间。',
       4100, 0, 0, 60, 1
FROM adventure_scene s WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_location
    (scene_id, code, name, description, altitude_m, is_start, is_end, sort_order, status)
SELECT s.id, 'xiniuhai', '犀牛海',
       '旅程终点。完成体验后按原路安全返程；现实出行请遵循景区管理要求与天气提示。',
       4300, 0, 1, 70, 1
FROM adventure_scene s WHERE s.code = 'haizigou';

-- 往返各一条连接（单向记录），保证 MOVE 校验明确。
INSERT IGNORE INTO adventure_location_link
    (scene_id, from_location_id, to_location_id, distance_m, duration_min, energy_cost, difficulty, status)
SELECT s.id, f.id, t.id, 1500, 30, 8, 'EASY', 1
FROM adventure_scene s
JOIN adventure_location f ON f.scene_id = s.id AND f.code = 'goukou'
JOIN adventure_location t ON t.scene_id = s.id AND t.code = 'guozhuangping'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_location_link
    (scene_id, from_location_id, to_location_id, distance_m, duration_min, energy_cost, difficulty, status)
SELECT s.id, f.id, t.id, 1500, 30, 8, 'EASY', 1
FROM adventure_scene s
JOIN adventure_location f ON f.scene_id = s.id AND f.code = 'guozhuangping'
JOIN adventure_location t ON t.scene_id = s.id AND t.code = 'goukou'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_location_link
    (scene_id, from_location_id, to_location_id, distance_m, duration_min, energy_cost, difficulty, status)
SELECT s.id, f.id, t.id, 1800, 40, 12, 'MEDIUM', 1
FROM adventure_scene s
JOIN adventure_location f ON f.scene_id = s.id AND f.code = 'guozhuangping'
JOIN adventure_location t ON t.scene_id = s.id AND t.code = 'chaoshanping'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_location_link
    (scene_id, from_location_id, to_location_id, distance_m, duration_min, energy_cost, difficulty, status)
SELECT s.id, f.id, t.id, 1800, 40, 12, 'MEDIUM', 1
FROM adventure_scene s
JOIN adventure_location f ON f.scene_id = s.id AND f.code = 'chaoshanping'
JOIN adventure_location t ON t.scene_id = s.id AND t.code = 'guozhuangping'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_location_link
    (scene_id, from_location_id, to_location_id, distance_m, duration_min, energy_cost, difficulty, status)
SELECT s.id, f.id, t.id, 3000, 60, 15, 'MEDIUM', 1
FROM adventure_scene s
JOIN adventure_location f ON f.scene_id = s.id AND f.code = 'chaoshanping'
JOIN adventure_location t ON t.scene_id = s.id AND t.code = 'dajianbao'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_location_link
    (scene_id, from_location_id, to_location_id, distance_m, duration_min, energy_cost, difficulty, status)
SELECT s.id, f.id, t.id, 3000, 60, 15, 'MEDIUM', 1
FROM adventure_scene s
JOIN adventure_location f ON f.scene_id = s.id AND f.code = 'dajianbao'
JOIN adventure_location t ON t.scene_id = s.id AND t.code = 'chaoshanping'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_location_link
    (scene_id, from_location_id, to_location_id, distance_m, duration_min, energy_cost, difficulty, status)
SELECT s.id, f.id, t.id, 2500, 50, 14, 'MEDIUM', 1
FROM adventure_scene s
JOIN adventure_location f ON f.scene_id = s.id AND f.code = 'dajianbao'
JOIN adventure_location t ON t.scene_id = s.id AND t.code = 'dahaizi'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_location_link
    (scene_id, from_location_id, to_location_id, distance_m, duration_min, energy_cost, difficulty, status)
SELECT s.id, f.id, t.id, 2500, 50, 14, 'MEDIUM', 1
FROM adventure_scene s
JOIN adventure_location f ON f.scene_id = s.id AND f.code = 'dahaizi'
JOIN adventure_location t ON t.scene_id = s.id AND t.code = 'dajianbao'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_location_link
    (scene_id, from_location_id, to_location_id, distance_m, duration_min, energy_cost, difficulty, status)
SELECT s.id, f.id, t.id, 1200, 35, 8, 'EASY', 1
FROM adventure_scene s
JOIN adventure_location f ON f.scene_id = s.id AND f.code = 'dahaizi'
JOIN adventure_location t ON t.scene_id = s.id AND t.code = 'huahaizi'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_location_link
    (scene_id, from_location_id, to_location_id, distance_m, duration_min, energy_cost, difficulty, status)
SELECT s.id, f.id, t.id, 1200, 35, 8, 'EASY', 1
FROM adventure_scene s
JOIN adventure_location f ON f.scene_id = s.id AND f.code = 'huahaizi'
JOIN adventure_location t ON t.scene_id = s.id AND t.code = 'dahaizi'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_location_link
    (scene_id, from_location_id, to_location_id, distance_m, duration_min, energy_cost, difficulty, status)
SELECT s.id, f.id, t.id, 2000, 45, 12, 'HARD', 1
FROM adventure_scene s
JOIN adventure_location f ON f.scene_id = s.id AND f.code = 'huahaizi'
JOIN adventure_location t ON t.scene_id = s.id AND t.code = 'xiniuhai'
WHERE s.code = 'haizigou';

INSERT IGNORE INTO adventure_location_link
    (scene_id, from_location_id, to_location_id, distance_m, duration_min, energy_cost, difficulty, status)
SELECT s.id, f.id, t.id, 2000, 45, 12, 'HARD', 1
FROM adventure_scene s
JOIN adventure_location f ON f.scene_id = s.id AND f.code = 'xiniuhai'
JOIN adventure_location t ON t.scene_id = s.id AND t.code = 'huahaizi'
WHERE s.code = 'haizigou';
