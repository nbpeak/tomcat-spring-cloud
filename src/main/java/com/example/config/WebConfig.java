package com.example.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web配置类 - 配置静态资源和默认页面
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    /**
     * 配置静态资源处理 - 对于WAR部署，静态资源由Tomcat直接处理
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // WAR部署时，静态资源由外部Tomcat处理，这里不需要特殊配置
    }

    /**
     * 配置默认页面映射
     */
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
    }
}
