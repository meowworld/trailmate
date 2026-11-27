-- =============================================================
-- TrailMate V6：地点相册与本地参考图
-- 执行方式（手动，PowerShell）：
--   mysql -uroot -p --default-character-set=utf8mb4 -e "source database/V6__adventure_location_gallery.sql"
-- 注意：图片为本地练习用意境参考素材，不代表实际地点实景。
-- =============================================================

USE trailmate;

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS adventure_location_photo (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    location_id BIGINT UNSIGNED NOT NULL COMMENT '地点 ID',
    image_url   VARCHAR(255)    NOT NULL COMMENT '前端静态图片路径',
    motion_url  VARCHAR(255)             DEFAULT NULL COMMENT '可选动态影像路径',
    caption     VARCHAR(100)             DEFAULT NULL COMMENT '相册短标题',
    alt_text    VARCHAR(200)             DEFAULT NULL COMMENT '无障碍描述',
    sort_order  INT             NOT NULL DEFAULT 0 COMMENT '节点内展示顺序',
    status      TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1 启用，0 停用',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_adventure_location_photo_sort (location_id, sort_order),
    KEY idx_adventure_location_photo_location (location_id),
    CONSTRAINT fk_adventure_location_photo_location
        FOREIGN KEY (location_id) REFERENCES adventure_location (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '地点相册（本地参考素材）';

INSERT INTO adventure_location_photo
    (location_id, image_url, motion_url, caption, alt_text, sort_order, status)
SELECT l.id, p.image_url, p.motion_url, p.caption, p.alt_text, p.sort_order, 1
FROM adventure_location l
JOIN adventure_scene s ON s.id = l.scene_id AND s.code = 'haizigou'
JOIN (
    SELECT 'goukou' AS code, '/scenes/haizigou/01-goukou-valley.webp' AS image_url,
           '/scenes/haizigou/01-goukou-valley.mp4' AS motion_url,
           '雪山与草甸' AS caption, '山谷草甸与远处雪山的徒步意境参考图' AS alt_text, 1 AS sort_order
    UNION ALL SELECT 'goukou', '/scenes/haizigou/02-goukou-meadow.webp',
           '/scenes/haizigou/02-goukou-meadow.mp4', '云雾山谷',
           '云雾笼罩的绿色山谷徒步意境参考图', 2
    UNION ALL SELECT 'goukou', '/scenes/haizigou/03-goukou-snow-portrait.webp',
           NULL, '雪中留影', '徒步者在雪夜拍照的意境参考图', 3
    UNION ALL SELECT 'guozhuangping', '/scenes/haizigou/17-guozhuangping-hikers.webp',
           NULL, '山脊同行', '徒步者在山脊远眺雪山的意境参考图', 1
    UNION ALL SELECT 'guozhuangping', '/scenes/haizigou/18-guozhuangping-portrait.webp',
           NULL, '回望群山', '穿黄色外套的徒步者在山野拍照的意境参考图', 2
    UNION ALL SELECT 'guozhuangping', '/scenes/haizigou/19-guozhuangping-village.webp',
           NULL, '山谷村落', '群山环抱的山谷村落意境参考图', 3
    UNION ALL SELECT 'chaoshanping', '/scenes/haizigou/09-chaoshanping-sunset.webp',
           '/scenes/haizigou/09-chaoshanping-sunset.mp4', '日照金山',
           '日落时雪山泛金的徒步意境参考图', 1
    UNION ALL SELECT 'chaoshanping', '/scenes/haizigou/10-chaoshanping-peak.webp',
           '/scenes/haizigou/10-chaoshanping-peak.mp4', '群峰之间',
           '粉色晚霞中的雪山主峰意境参考图', 2
    UNION ALL SELECT 'chaoshanping', '/scenes/haizigou/11-chaoshanping-portrait.webp',
           '/scenes/haizigou/11-chaoshanping-portrait.mp4', '把风景留在身后',
           '徒步者背对镜头眺望雪山的意境参考图', 3
    UNION ALL SELECT 'dajianbao', '/scenes/haizigou/16-dajianbao-forest.webp',
           '/scenes/haizigou/16-dajianbao-forest.mp4', '林间休息',
           '徒步者在森林倒木旁休息的意境参考图', 1
    UNION ALL SELECT 'dajianbao', '/scenes/haizigou/15-dajianbao-meal.webp',
           '/scenes/haizigou/15-dajianbao-meal.mp4', '热汤与人间烟火',
           '山谷徒步途中热食补给的意境参考图', 2
    UNION ALL SELECT 'dajianbao', '/scenes/haizigou/20-dajianbao-hiker.webp',
           NULL, '向雪山出发', '徒步者站在森林与雪山之间的意境参考图', 3
    UNION ALL SELECT 'dahaizi', '/scenes/haizigou/13-dahaizi-snowpeak.webp',
           '/scenes/haizigou/13-dahaizi-snowpeak.mp4', '雪峰初醒',
           '清晨光照雪山的徒步意境参考图', 1
    UNION ALL SELECT 'dahaizi', '/scenes/haizigou/14-dahaizi-valley.webp',
           '/scenes/haizigou/14-dahaizi-valley.mp4', '山色层叠',
           '层叠山谷与高山雪峰的意境参考图', 2
    UNION ALL SELECT 'dahaizi', '/scenes/haizigou/05-dahaizi-snow-portrait.webp',
           NULL, '高原冬日', '徒步者在雪夜拍照的意境参考图', 3
    UNION ALL SELECT 'huahaizi', '/scenes/haizigou/04-huahaizi-snowfield.webp',
           NULL, '雪原留影', '雪原与远处雪山的意境参考图', 1
    UNION ALL SELECT 'huahaizi', '/scenes/haizigou/07-huahaizi-breakfast.webp',
           NULL, '窗边早餐', '徒步者在山中木屋窗边用餐的意境参考图', 2
    UNION ALL SELECT 'huahaizi', '/scenes/haizigou/08-huahaizi-window-view.webp',
           NULL, '推窗见山', '从木屋望向雪山的意境参考图', 3
    UNION ALL SELECT 'xiniuhai', '/scenes/haizigou/06-xiniuhai-cabin.webp',
           NULL, '山中小屋', '徒步后在山中木屋休息的意境参考图', 1
    UNION ALL SELECT 'xiniuhai', '/scenes/haizigou/12-xiniuhai-road.webp',
           '/scenes/haizigou/12-xiniuhai-road.mp4', '通往雪峰的路',
           '森林公路尽头是雪山的意境参考图', 2
) p ON p.code = l.code
ON DUPLICATE KEY UPDATE
    image_url = VALUES(image_url),
    motion_url = VALUES(motion_url),
    caption = VALUES(caption),
    alt_text = VALUES(alt_text),
    status = VALUES(status);
