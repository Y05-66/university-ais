package com.ais.config;

import cn.dev33.satoken.annotation.SaIgnore;
import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sa-Token 安全配置。
 *
 * <p>注册全局登录拦截器，对未公开接口进行身份验证。
 * 通过 {@code excludePathPatterns} 列出免登录的公开接口路径。
 *
 * <p>公开接口分类：
 * <ul>
 *   <li>认证接口 — /auth/login（登录入口）</li>
 *   <li>基础数据查询 — 学院/专业/班级/课程的列表接口（下拉框用）</li>
 *   <li>文件资源 — /upload/avatar 头像读取（img 标签无法携带 Token）</li>
 *   <li>文档资源 — Swagger/Knife4j 文档地址</li>
 * </ul>
 *
 * <p>以下接口必须登录后访问，不得放入免登录清单：
 * 个人数据查询（成绩、课表、选课）、系统管理（用户/角色/菜单/日志/字典）、
 * 文件上传、AI 助手、统计报表等，均要求携带有效 Token。
 */
@Configuration
public class SaTokenConfig implements WebMvcConfigurer {

    /**
     * 注册 Sa-Token 拦截器。
     *
     * <p>拦截所有请求，对未排除的路径检查登录状态。
     * 未登录用户访问受保护接口时，Sa-Token 会抛出 NotLoginException，
     * 由全局异常处理器返回 401 响应。
     *
     * @param registry MVC 拦截器注册表
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SaInterceptor(handle -> StpUtil.checkLogin()))
                .addPathPatterns("/**")
                .excludePathPatterns(
                        // 登录接口（无 Token 可访问）
                        "/auth/login",
                        "/api/auth/login",
                        // 基础数据查询（下拉框常用）
                        "/basic/semester/list", "/api/basic/semester/list",
                        "/basic/college/list", "/api/basic/college/list",
                        "/basic/major/page", "/api/basic/major/page",
                        "/basic/class/list", "/api/basic/class/list",
                        "/basic/class/page", "/api/basic/class/page",
                        // 课程相关（选课下拉框）
                        "/course/page", "/api/course/page",
                        "/course/list", "/api/course/list",
                        "/course-offer/page", "/api/course-offer/page",
                        "/course-offer/list", "/api/course-offer/list",
                        // 头像等文件资源展示（img 标签无法携带 Token）
                        "/upload/**", "/avatar/**",
                        "/api/upload/**", "/api/avatar/**",
                        // 文档和静态资源
                        "/doc.html", "/webjars/**",
                        "/v3/api-docs/**", "/swagger-resources/**",
                        "/favicon.ico", "/error",
                        // 验证码接口（免登录）
                        "/captcha", "/api/captcha",
                        "/auth/captcha", "/api/auth/captcha",
                        "/captcha/verify", "/api/captcha/verify",
                        "/auth/captcha/verify", "/api/auth/captcha/verify"
                );
    }
}