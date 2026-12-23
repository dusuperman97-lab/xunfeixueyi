CREATE TABLE IF NOT EXISTS `wechat_student_binding` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `student_id` INT NOT NULL COMMENT '学生ID',
    `app_id` VARCHAR(64) NOT NULL COMMENT '微信小程序 appid',
    `open_id` VARCHAR(128) NOT NULL COMMENT '微信 openid',
    `union_id` VARCHAR(128) NULL COMMENT '微信 unionid',
    `bind_status` VARCHAR(32) NOT NULL DEFAULT 'BOUND' COMMENT '绑定状态',
    `bind_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '绑定时间',
    `last_login_time` TIMESTAMP NULL COMMENT '最后登录时间',
    `last_login_ip` VARCHAR(64) NULL COMMENT '最后登录 IP',
    `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY `uk_wechat_app_open` (`app_id`, `open_id`),
    UNIQUE KEY `uk_wechat_app_student` (`app_id`, `student_id`),
    KEY `idx_wechat_student` (`student_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='微信小程序学生绑定表';

CREATE TABLE IF NOT EXISTS `miniapp_bind_ticket` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `ticket` VARCHAR(64) NOT NULL COMMENT '绑定票据',
    `app_id` VARCHAR(64) NOT NULL COMMENT '微信小程序 appid',
    `open_id` VARCHAR(128) NOT NULL COMMENT '微信 openid',
    `union_id` VARCHAR(128) NULL COMMENT '微信 unionid',
    `expires_at` TIMESTAMP NOT NULL COMMENT '过期时间',
    `consumed_at` TIMESTAMP NULL COMMENT '消费时间',
    `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY `uk_miniapp_bind_ticket` (`ticket`),
    KEY `idx_miniapp_bind_open` (`app_id`, `open_id`),
    KEY `idx_miniapp_bind_expires` (`expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='微信小程序绑定短票据表';
