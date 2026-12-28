package com.ais.notice.service.impl;

import com.ais.common.result.PageResult;
import com.ais.notice.entity.Notice;
import com.ais.notice.entity.NoticeRead;
import com.ais.notice.mapper.NoticeMapper;
import com.ais.notice.mapper.NoticeReadMapper;
import com.ais.notice.service.NoticeService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 通知公告服务实现类。
 *
 * <p>提供公告的分页查询、增删改操作和过期清理功能。
 * 查询时自动过滤已过期的公告。
 */
@Service
public class NoticeServiceImpl extends ServiceImpl<NoticeMapper, Notice> implements NoticeService {

    private final NoticeReadMapper noticeReadMapper;

    public NoticeServiceImpl(NoticeReadMapper noticeReadMapper) {
        this.noticeReadMapper = noticeReadMapper;
    }

    @Override
    public PageResult<Notice> pageQuery(Map<String, Object> params, long current, long size) {
        LambdaQueryWrapper<Notice> wrapper = buildWrapper(params);
        // "只看未读"支持：过滤掉当前用户已读的通知，保证分页总数准确
        if (Boolean.TRUE.equals(params.get("unreadOnly"))) {
            Long userId = (Long) params.get("userId");
            if (userId != null) {
                List<Long> readIds = noticeReadMapper.selectList(
                                new LambdaQueryWrapper<NoticeRead>()
                                        .eq(NoticeRead::getUserId, userId))
                        .stream().map(NoticeRead::getNoticeId).collect(Collectors.toList());
                if (!readIds.isEmpty()) {
                    wrapper.notIn(Notice::getId, readIds);
                }
            }
        }
        IPage<Notice> page = baseMapper.selectPage(new Page<>(current, size), wrapper);
        return PageResult.of(page);
    }

    @Override
    public boolean save(Notice notice) {
        // 如果已发布且未设置过期时间，自动设置为3天后
        if (notice.getStatus() != null && notice.getStatus() == 1 && notice.getExpireTime() == null) {
            notice.setExpireTime(LocalDateTime.now().plusDays(3));
        }
        return super.save(notice);
    }

    @Override
    public boolean updateById(Notice notice) {
        // 如果更新为已发布状态且未设置过期时间
        if (notice.getStatus() != null && notice.getStatus() == 1 && notice.getExpireTime() == null) {
            notice.setExpireTime(LocalDateTime.now().plusDays(3));
        }
        return super.updateById(notice);
    }

    @Override
    public boolean removeById(java.io.Serializable id) {
        return baseMapper.deleteById(id) > 0;
    }

    @Override
    public void markRead(Long userId, Long noticeId) {
        if (userId == null || noticeId == null) {
            return;
        }
        // 幂等：已存在已读记录则跳过
        LambdaQueryWrapper<NoticeRead> query = new LambdaQueryWrapper<>();
        query.eq(NoticeRead::getNoticeId, noticeId).eq(NoticeRead::getUserId, userId);
        Long count = noticeReadMapper.selectCount(query);
        if (count != null && count > 0) {
            return;
        }
        NoticeRead read = new NoticeRead();
        read.setNoticeId(noticeId);
        read.setUserId(userId);
        read.setReadTime(LocalDateTime.now());
        noticeReadMapper.insert(read);
    }

    @Override
    public void fillReadStatus(List<Notice> notices, Long userId) {
        if (CollectionUtils.isEmpty(notices) || userId == null) {
            return;
        }
        List<Long> noticeIds = notices.stream().map(Notice::getId).collect(Collectors.toList());
        LambdaQueryWrapper<NoticeRead> query = new LambdaQueryWrapper<>();
        query.in(NoticeRead::getNoticeId, noticeIds).eq(NoticeRead::getUserId, userId);
        List<NoticeRead> reads = noticeReadMapper.selectList(query);
        Set<Long> readIds = reads.stream().map(NoticeRead::getNoticeId).collect(Collectors.toSet());
        for (Notice notice : notices) {
            notice.setIsRead(readIds.contains(notice.getId()));
        }
    }

    /**
     * 过期通知清理：删除已过期且未删除的通知
     */
    @Override
    public int cleanupExpiredNotices() {
        LambdaQueryWrapper<Notice> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Notice::getStatus, 1) // 已发布
               .lt(Notice::getExpireTime, LocalDateTime.now()) // 已过期
               .eq(Notice::getDeleted, 0); // 未删除
        return baseMapper.delete(wrapper);
    }

    private com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Notice> buildWrapper(Map<String, Object> params) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Notice> w =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        w.like(StringUtils.hasText((String) params.get("title")), Notice::getTitle, params.get("title"));
        w.eq(params.get("type") != null, Notice::getType, params.get("type"));
        w.eq(params.get("status") != null, Notice::getStatus, params.get("status"));
        // 查询时排除已过期的通知
        w.and(wrapper -> wrapper
                .isNull(Notice::getExpireTime)
                .or()
                .ge(Notice::getExpireTime, LocalDateTime.now())
        );
        // 目标角色精确匹配
        w.eq(params.get("targetRoleEq") != null, Notice::getTargetRole, params.get("targetRoleEq"));
        // 目标角色匹配（targetRole 为空或等于指定角色，用于普通用户可见范围过滤）
        String targetRoleMatch = params.get("targetRoleMatch") == null ? null : String.valueOf(params.get("targetRoleMatch"));
        if (StringUtils.hasText(targetRoleMatch)) {
            w.and(wrapper -> wrapper
                    .isNull(Notice::getTargetRole)
                    .or()
                    .eq(Notice::getTargetRole, targetRoleMatch)
            );
        }
        w.orderByDesc(Notice::getTopFlag).orderByDesc(Notice::getPublishTime);
        return w;
    }
}