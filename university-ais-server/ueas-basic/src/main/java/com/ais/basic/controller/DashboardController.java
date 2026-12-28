package com.ais.basic.controller;

import com.ais.basic.service.DashboardService;
import com.ais.basic.util.UserContextUtil;
import com.ais.common.result.R;
import com.ais.basic.dto.DashboardStats;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 数据看板控制器。
 */
@Tag(name = "数据看板")
@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;
    private final UserContextUtil userContextUtil;

    /**
     * 获取当前登录用户的首页统计数据。
     *
     * <p>此接口不允许匿名访问，未登录用户由全局 Sa-Token 拦截器拦截，
     * 统计内容按当前登录用户的 userType 隔离（管理员全校/教师个人/学生个人）。
     */
    @Operation(summary = "获取首页统计数据")
    @GetMapping("/stats")
    public R<DashboardStats> getStats() {
        Integer userType = userContextUtil.getUserType();
        return R.ok(dashboardService.getDashboardStats(userType));
    }
}