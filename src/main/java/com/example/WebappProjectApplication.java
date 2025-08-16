package com.example;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.ImportResource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Spring Boot应用程序主类
 * 支持WAR包部署到外部Tomcat
 * 同时加载传统的XML配置文件
 * 启用Spring Cloud服务发现
 */
@SpringBootApplication
@EnableDiscoveryClient
@ImportResource("classpath:applicationContext.xml")
public class WebappProjectApplication extends SpringBootServletInitializer {
    
    private static final Logger logger = LoggerFactory.getLogger(WebappProjectApplication.class);


    /**
     * 主入口方法 - 用于独立运行Spring Boot应用
     */
    public static void main(String[] args) {
        SpringApplication.run(WebappProjectApplication.class, args);
    }

    /**
     * 配置WAR包部署 - 用于部署到外部Tomcat
     */
    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
        return application.sources(WebappProjectApplication.class);
    }

}
