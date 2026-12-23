SET NAMES utf8mb4;
INSERT INTO mood_tag (tag_name, sort_order) VALUES
    ('学习', 1),
    ('工作', 2),
    ('家庭', 3),
    ('感情', 4),
    ('朋友', 5),
    ('运动', 6),
    ('睡眠', 7),
    ('健康', 8),
    ('美食', 9),
    ('娱乐', 10),
    ('天气', 11),
    ('其他', 12)
ON DUPLICATE KEY UPDATE tag_name = mood_tag.tag_name;
