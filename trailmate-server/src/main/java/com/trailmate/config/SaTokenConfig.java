package com.trailmate.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * SaToken 认证拦截：/api/** 默认需要登录，注册、登录与健康检查开放。
 */
@Configuration
public class SaTokenConfig implements WebMvcConfigurer {

    private static final String[] PUBLIC_APIS = {
            "/api/auth/register",
            "/api/auth/login",
            "/api/system/health"
    };

    /**
     * 注册 SaToken 登录拦截器：除公开 API 外，所有 {@code /api/**} 请求必须先登录。
     *
     * @param registry Spring MVC 拦截器注册表
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SaInterceptor(handle -> SaRouter
                        .match("/api/**")
                        .notMatch(PUBLIC_APIS)
                        .check(router -> StpUtil.checkLogin())))
                .addPathPatterns("/**");
    }
}
