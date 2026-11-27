-- =============================================================
-- TrailMate V2：装备字典与行前准备
-- 执行方式（手动，PowerShell）：
--   mysql -uroot -p --default-character-set=utf8mb4 -e "source database/V2__gear_and_preparation.sql"
-- 注意：已执行脚本不可直接修改，结构变更请新增 V3、V4 脚本。
-- =============================================================

USE trailmate;

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS gear_item (
    id               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    code             VARCHAR(50)     NOT NULL COMMENT '稳定编码，如 rain_jacket',
    name             VARCHAR(100)    NOT NULL COMMENT '展示名称',
    category         VARCHAR(30)     NOT NULL COMMENT 'FOOTWEAR/CLOTHING/SAFETY/FOOD/WATER/TOOL/OTHER',
    description      VARCHAR(500)             DEFAULT NULL COMMENT '用途说明',
    required_default TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否默认必需',
    weight_grams     INT                      DEFAULT NULL COMMENT '参考重量（克），不参与规则计算',
    sort_order       INT             NOT NULL DEFAULT 0 COMMENT '展示顺序',
    status           TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1 上架，0 停用',
    create_time      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_gear_item_code (code),
    KEY idx_gear_item_category_sort (category, sort_order)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '装备字典';

CREATE TABLE IF NOT EXISTS hiker_gear (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id      BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    gear_item_id BIGINT UNSIGNED NOT NULL COMMENT '装备 ID',
    prepared     TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否已准备',
    note         VARCHAR(255)             DEFAULT NULL COMMENT '备注',
    create_time  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_hiker_gear_user_item (user_id, gear_item_id),
    KEY idx_hiker_gear_user_prepared (user_id, prepared),
    CONSTRAINT fk_hiker_gear_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_hiker_gear_item FOREIGN KEY (gear_item_id) REFERENCES gear_item (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户装备准备状态';

-- 首批海子沟装备：10 项，其中 7 项默认必需。
-- 种子数据可重复执行；内容调整请新增 V4+ 脚本，不直接修改本文件。
INSERT INTO gear_item (code, name, category, description, required_default, weight_grams, sort_order, status)
VALUES
    ('hiking_boots',    '登山鞋',       'FOOTWEAR', '抓地防滑的徒步鞋，出发前检查鞋底与鞋带',           1, 900,  10, 1),
    ('rain_jacket',     '冲锋衣',       'CLOTHING', '防风防雨的外层，山区天气变化快',                   1, 300,  20, 1),
    ('warm_layer',      '保暖层',       'CLOTHING', '保暖中层，高海拔昼夜温差大',                       1, 400,  30, 1),
    ('headlamp',        '头灯',         'SAFETY',   '头灯与备用电池，防止行程延误走夜路',               1, 100,  40, 1),
    ('first_aid_kit',   '急救包',       'SAFETY',   '创可贴、消毒用品与常用药品',                       1, 300,  50, 1),
    ('water_bottle',    '饮用水',       'WATER',    '按行程时长准备饮水与备用补水（虚拟设定）',         1, 200,  60, 1),
    ('energy_food',     '能量食品',     'FOOD',     '高热量路餐与应急食品',                             1, 400,  70, 1),
    ('trekking_poles',  '登山杖',       'TOOL',     '减轻上下坡时的腿部负担，可选',                     0, 500,  80, 1),
    ('offline_map',     '离线地图',     'TOOL',     '提前下载离线地图，并告知同行者行程与返程时间',     0, 0,    90, 1),
    ('sun_protection',  '防晒用品',     'OTHER',    '防晒霜、帽子与墨镜，高海拔紫外线强',               0, 100, 100, 1)
AS new
ON DUPLICATE KEY UPDATE
    name             = new.name,
    category         = new.category,
    description      = new.description,
    required_default = new.required_default,
    weight_grams     = new.weight_grams,
    sort_order       = new.sort_order,
    status           = new.status;
