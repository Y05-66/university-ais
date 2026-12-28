-- 新增通知已读记录表，用于支持"我的通知"已读/未读状态与标记已读功能
CREATE TABLE IF NOT EXISTS `notice_read` (
  `id`         BIGINT    NOT NULL AUTO_INCREMENT,
  `notice_id`  BIGINT    NOT NULL COMMENT '通知公告ID',
  `user_id`    BIGINT    NOT NULL COMMENT '已读用户ID',
  `read_time`  DATETIME  NOT NULL COMMENT '已读时间',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`    TINYINT   NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_notice_user` (`notice_id`, `user_id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知已读记录表';