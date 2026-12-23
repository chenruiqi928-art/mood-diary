-- 在新建空库中执行。禁止覆盖已有业务表。
SET NAMES utf8mb4;
SET time_zone = '+08:00';

CREATE TABLE sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL COMMENT '仅保存密码哈希',
    nickname VARCHAR(50) NOT NULL,
   
    role VARCHAR(10) NOT NULL DEFAULT 'USER' CHECK (role IN ('USER','ADMIN')),
    status TINYINT NOT NULL DEFAULT 1 CHECK (status IN (0,1)),
    create_time DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    update_time DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE diary (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    title VARCHAR(100),
    content TEXT,
    mood_type VARCHAR(20) NOT NULL CHECK (mood_type IN ('开心','平静','兴奋','难过','焦虑','生气','疲惫','迷茫')),
    mood_score TINYINT NOT NULL CHECK (mood_score BETWEEN 1 AND 10),
    record_type TINYINT NOT NULL COMMENT '0 快速记录，1 完整日记',
    record_time DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    create_time DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    update_time DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CHECK ((record_type = 0 AND content IS NULL) OR
           (record_type = 1 AND content IS NOT NULL AND CHAR_LENGTH(TRIM(content)) BETWEEN 1 AND 5000)),
    INDEX idx_user_time (user_id, record_time),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE mood_tag (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tag_name VARCHAR(30) NOT NULL UNIQUE,
    sort_order INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 删除日记时只清理关联，保留公共标签。
CREATE TABLE diary_tag (
    diary_id BIGINT NOT NULL,
    tag_id BIGINT NOT NULL,
    PRIMARY KEY (diary_id, tag_id),
    FOREIGN KEY (diary_id) REFERENCES diary(id) ON DELETE CASCADE,
    FOREIGN KEY (tag_id) REFERENCES mood_tag(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE ai_analysis (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    diary_id BIGINT NOT NULL UNIQUE,
    emotions JSON NOT NULL,
    reason TEXT NOT NULL,
    comfort TEXT NOT NULL,
    suggestions JSON NOT NULL,
    create_time DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    update_time DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    FOREIGN KEY (diary_id) REFERENCES diary(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

