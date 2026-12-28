package com.ais.notice.mapper;

import com.ais.notice.entity.NoticeRead;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 通知已读记录数据访问对象。
 *
 * <p>继承 MyBatis-Plus BaseMapper，提供已读记录表的基础 CRUD 操作。
 */
@Mapper
public interface NoticeReadMapper extends BaseMapper<NoticeRead> {
}