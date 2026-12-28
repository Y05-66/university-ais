package com.ais.notice.controller;

import com.ais.common.result.PageResult;
import com.ais.common.result.R;
import com.ais.common.result.ResultCode;
import com.ais.notice.entity.Notice;
import com.ais.notice.service.NoticeService;
import com.ais.security.util.SaTokenUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.util.StringUtils;

import java.util.Map;

/**
 * 通知公告控制器。
 *
 * <p>提供公告的分页查询、详情获取、新增、修改和删除功能。
 * 管理员可管理全部公告，教师只能管理自己发布的公告。
 */
@Tag(name = "通知公告")
@RestController
@RequestMapping("/notice")
@RequiredArgsConstructor
@Slf4j
public class NoticeController {

    private final NoticeService noticeService;

    @Operation(summary = "分页查询公告列表")
    @GetMapping("/page")
    public R<PageResult<Notice>> page(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "20") long size,
            Map<String, Object> params) {
        // 普通用户（学生/教师）强制只看已发布公告，并且 targetRole 为空或与自身角色匹配
        boolean isManager = SaTokenUtil.hasRole("ROLE_ADMIN") || SaTokenUtil.hasRole("ROLE_ACADEMIC");
        if (!isManager) {
            params.put("status", 1);
            String targetRole = resolveTargetRole();
            if (targetRole != null) {
                params.put("targetRoleMatch", targetRole);
            }
        }
        // "只看未读"由后端过滤，保证分页总数准确
        Long currentUserId = SaTokenUtil.getCurrentUserId();
        if (currentUserId != null) {
            params.put("userId", currentUserId);
            if ("1".equals(String.valueOf(params.get("unread")))
                    || Boolean.TRUE.equals(params.get("unread"))) {
                params.put("unreadOnly", true);
            }
        }
        PageResult<Notice> result = noticeService.pageQuery(params, current, size);
        // 填充当前用户的已读状态
        if (currentUserId != null) {
            noticeService.fillReadStatus(result.getList(), currentUserId);
        }
        return R.ok(result);
    }

    @Operation(summary = "根据ID查询公告详情")
    @GetMapping("/{id}")
    public R<Notice> getById(@PathVariable Long id) {
        Notice notice = noticeService.getById(id);
        if (notice == null) {
            return R.fail(ResultCode.NOT_FOUND);
        }
        // 普通用户只能查看已发布且目标角色匹配的公告
        boolean isManager = SaTokenUtil.hasRole("ROLE_ADMIN") || SaTokenUtil.hasRole("ROLE_ACADEMIC");
        if (!isManager) {
            if (notice.getStatus() == null || notice.getStatus() != 1) {
                return R.fail(ResultCode.FORBIDDEN);
            }
            String targetRole = resolveTargetRole();
            if (targetRole == null
                    || (StringUtils.hasText(notice.getTargetRole()) && !targetRole.equals(notice.getTargetRole()))) {
                return R.fail(ResultCode.FORBIDDEN);
            }
        }
        return R.ok(notice);
    }

    @Operation(summary = "新增公告")
    @PostMapping
    public R<Void> add(@RequestBody Notice notice) {
        if (!SaTokenUtil.hasRole("ROLE_ADMIN") && !SaTokenUtil.hasRole("ROLE_ACADEMIC")) {
            return R.fail(ResultCode.FORBIDDEN);
        }
        if (notice == null || notice.getTitle() == null || notice.getContent() == null || notice.getType() == null) {
            return R.fail("公告标题、内容和类型不能为空");
        }
        // 自动填充发布者ID（前端不传，由服务端从登录态获取）
        Long currentUserId = SaTokenUtil.getCurrentUserId();
        if (currentUserId != null) {
            notice.setPublisherId(currentUserId);
        }
        if (notice.getStatus() == null) {
            notice.setStatus(1);
        }
        // 如果已发布，自动设置过期时间为3天后
        if (notice.getStatus() == 1 && notice.getExpireTime() == null) {
            notice.setExpireTime(java.time.LocalDateTime.now().plusDays(3));
        }
        log.info("新增公告: id={}", notice.getId()); noticeService.save(notice);
        return R.ok();
    }

    @Operation(summary = "修改公告")
    @PutMapping
    public R<Void> update(@RequestBody Notice notice) {
        if (!SaTokenUtil.hasRole("ROLE_ADMIN") && !SaTokenUtil.hasRole("ROLE_ACADEMIC")) {
            return R.fail(ResultCode.FORBIDDEN);
        }
        if (notice == null || notice.getId() == null) {
            return R.fail("公告ID不能为空");
        }
        // 如果更新为已发布且未设置过期时间
        if (notice.getStatus() != null && notice.getStatus() == 1 && notice.getExpireTime() == null) {
            notice.setExpireTime(java.time.LocalDateTime.now().plusDays(3));
        }
        log.info("更新公告: id={}", notice.getId()); noticeService.updateById(notice);
        return R.ok();
    }

    @Operation(summary = "删除公告")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        if (!SaTokenUtil.hasRole("ROLE_ADMIN") && !SaTokenUtil.hasRole("ROLE_ACADEMIC")) {
            return R.fail(ResultCode.FORBIDDEN);
        }
        // 管理员可删除任意公告；教务/其他授权用户只能删除自己发布的公告
        if (!SaTokenUtil.hasRole("ROLE_ADMIN")) {
            Notice notice = noticeService.getById(id);
            Long currentUserId = SaTokenUtil.getCurrentUserId();
            if (notice == null || currentUserId == null || !currentUserId.equals(notice.getPublisherId())) {
                return R.fail(ResultCode.FORBIDDEN);
            }
        }
        log.info("删除公告: id={}", id); noticeService.removeById(id);
        return R.ok();
    }

    /**
     * 将当前登录用户角色转换为公告目标角色编码（admin 返回 null，表示可见全部）。
     *
     * @return student / teacher / null
     */
    private String resolveTargetRole() {
        if (SaTokenUtil.hasRole("ROLE_STUDENT")) {
            return "student";
        }
        if (SaTokenUtil.hasRole("ROLE_TEACHER")) {
            return "teacher";
        }
        return null;
    }

    @Operation(summary = "我的通知（按当前用户角色过滤）")
    @GetMapping("/my")
    public R<PageResult<Notice>> myPage(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "20") long size,
            Map<String, Object> params) {
        // 根据当前用户角色过滤：ADMIN 看到全部，TEACHER 看到自己的，STUDENT 只看公告类型
        Long currentUserId = SaTokenUtil.getCurrentUserId();
        if (currentUserId != null) {
            params.put("userId", currentUserId);
            if ("1".equals(String.valueOf(params.get("unread")))
                    || Boolean.TRUE.equals(params.get("unread"))) {
                params.put("unreadOnly", true);
            }
            if (SaTokenUtil.hasRole("ROLE_ADMIN")) {
                params.put("publisherId", currentUserId);
            } else if (SaTokenUtil.hasRole("ROLE_TEACHER")) {
                params.put("publisherId", currentUserId);
            } else {
                // 学生只看 status=1（已发布）的通知
                params.put("status", 1);
            }
        }
        PageResult<Notice> result = noticeService.pageQuery(params, current, size);
        if (currentUserId != null) {
            noticeService.fillReadStatus(result.getList(), currentUserId);
        }
        return R.ok(result);
    }

    @Operation(summary = "标记已读")
    @PostMapping("/{id}/read")
    public R<Void> markRead(@PathVariable Long id) {
        Long currentUserId = SaTokenUtil.getCurrentUserId();
        if (currentUserId == null) {
            return R.fail(ResultCode.UNAUTHORIZED);
        }
        Notice notice = noticeService.getById(id);
        if (notice == null) {
            return R.fail(ResultCode.NOT_FOUND);
        }
        noticeService.markRead(currentUserId, id);
        return R.ok();
    }
}