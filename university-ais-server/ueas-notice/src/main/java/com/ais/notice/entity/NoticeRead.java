package com.ais.notice.entity;

import com.ais.common.entity.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 通知已读记录实体。
 *
 * <p>对应数据库表 {@code notice_read}，记录每个用户已读的通知公告。
 * 用于支撑"我的通知"页面的已读/未读状态与"标记已读"功能。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("notice_read")
public class NoticeRead extends BaseEntity {
    /** 通知公告 ID */
    private Long noticeId;
    /** 已读用户 ID */
    private Long userId;
    /** 已读时间 */
    private java.time.LocalDateTime readTime;
}