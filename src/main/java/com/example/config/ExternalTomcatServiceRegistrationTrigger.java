package com.example.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.web.context.WebServerInitializedEvent;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import javax.servlet.ServletContext;

/**
 * 外部Tomcat环境下的服务注册触发器
 * 
 * 原理分析：
 * 1. 内嵌Tomcat: Spring Boot启动时会发布WebServerInitializedEvent事件
 * 2. 外部Tomcat: Spring Boot无法感知外部Web容器的启动，不会发布此事件
 * 3. Spring Cloud依赖WebServerInitializedEvent来触发服务注册
 * 
 * 解决方案：
 * 在ApplicationReadyEvent时手动发布WebServerInitializedEvent事件，
 * 模拟内嵌Tomcat的行为，触发Spring Cloud的标准服务注册机制
 */
@Component
public class ExternalTomcatServiceRegistrationTrigger {

    private static final Logger logger = LoggerFactory.getLogger(ExternalTomcatServiceRegistrationTrigger.class);

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private Environment environment;

    @Autowired
    private ServletWebServerApplicationContext applicationContext;

    @EventListener
    public void onApplicationReady(ApplicationReadyEvent event) {
        logger.info("Application ready, detecting external Tomcat environment");
        
        try {
            // 检查是否运行在外部Tomcat环境
            if (isRunningInExternalTomcat()) {
                logger.info("External Tomcat detected, triggering WebServerInitializedEvent for service registration");
                
                // 调试当前配置
                debugCurrentConfiguration();
                
                // 手动创建并发布WebServerInitializedEvent
                triggerWebServerInitializedEvent();
                
                logger.info("WebServerInitializedEvent triggered successfully");
            } else {
                logger.debug("Running in embedded server mode, no manual trigger needed");
            }
        } catch (Exception e) {
            logger.error("Failed to trigger WebServerInitializedEvent", e);
        }
    }

    /**
     * 检查是否运行在外部Tomcat环境
     */
    private boolean isRunningInExternalTomcat() {
        try {
            // 方法1: 检查ServletContext
            ServletContext servletContext = applicationContext.getServletContext();
            if (servletContext != null) {
                String serverInfo = servletContext.getServerInfo();
                if (serverInfo != null && serverInfo.toLowerCase().contains("tomcat")) {
                    logger.debug("Detected Tomcat from ServletContext: {}", serverInfo);
                    return true;
                }
            }
            
            // 方法2: 检查系统属性
            String catalinaBase = System.getProperty("catalina.base");
            String catalinaHome = System.getProperty("catalina.home");
            if (catalinaBase != null || catalinaHome != null) {
                logger.debug("Detected external Tomcat via system properties - catalina.base: {}, catalina.home: {}", 
                           catalinaBase, catalinaHome);
                return true;
            }
            
            // 方法3: 检查classpath特征
            String classPath = System.getProperty("java.class.path");
            if (classPath != null && (classPath.contains("catalina.jar") || classPath.contains("bootstrap.jar"))) {
                logger.debug("Detected external Tomcat via classpath");
                return true;
            }
            
            // 方法4: 检查Web服务器类型
            String serverPort = environment.getProperty("server.port");
            if (serverPort == null || serverPort.isEmpty()) {
                // 在外部容器中，server.port通常不会生效
                logger.debug("No server.port configured, likely external container");
                return true;
            }
            
            return false;
        } catch (Exception e) {
            logger.debug("Error detecting external Tomcat environment: {}", e.getMessage());
            return false;
        }
    }



    /**
     * 调试当前配置信息
     */
    private void debugCurrentConfiguration() {
        logger.info("=== Current Configuration Debug ===");
        logger.info("instance-ip-address: {}", environment.getProperty("spring.cloud.zookeeper.discovery.instance-ip-address"));
        logger.info("instance-port: {}", environment.getProperty("spring.cloud.zookeeper.discovery.instance-port"));
        logger.info("instance-id: {}", environment.getProperty("spring.cloud.zookeeper.discovery.instance-id"));
        logger.info("microservice.server.port: {}", environment.getProperty("microservice.server.port"));
        logger.info("server.port: {}", environment.getProperty("server.port"));
        logger.info("CUSTOM_HOST: {}", System.getenv("CUSTOM_HOST"));
        logger.info("CUSTOM_PORT: {}", System.getenv("CUSTOM_PORT"));
        logger.info("DETECTED_HOST_IP: {}", System.getProperty("DETECTED_HOST_IP"));
        logger.info("=== End Configuration Debug ===");
    }



    /**
     * 手动触发WebServerInitializedEvent事件
     */
    private void triggerWebServerInitializedEvent() {
        try {
            // 获取或推断端口号
            int port = getWebServerPort();
            
            // 创建自定义的WebServerInitializedEvent
            ExternalTomcatWebServerInitializedEvent webServerEvent = 
                new ExternalTomcatWebServerInitializedEvent(applicationContext, port);
            
            // 发布事件，触发Spring Cloud的服务注册
            eventPublisher.publishEvent(webServerEvent);
            
            logger.debug("Published WebServerInitializedEvent with port: {}", port);
        } catch (Exception e) {
            logger.error("Failed to create and publish WebServerInitializedEvent", e);
            throw e;
        }
    }

    /**
     * 获取Web服务器端口
     */
    private int getWebServerPort() {
        // 从Environment获取server.port配置（已经由WebInfConfPropertySourceLocator设置）
        String configuredPort = environment.getProperty("server.port");
        if (configuredPort != null && !configuredPort.isEmpty()) {
            try {
                int port = Integer.parseInt(configuredPort);
                if (port > 0) {
                    logger.debug("Using server.port configuration: {}", port);
                    return port;
                }
            } catch (NumberFormatException e) {
                logger.debug("Invalid server.port configuration: {}", configuredPort);
            }
        }
        
        // 如果没有配置，使用默认端口
        logger.warn("No server.port configuration found, using default: 8080");
        return 8080;
    }

    /**
     * 自定义WebServerInitializedEvent实现
     * 专门用于外部Tomcat环境
     */
    public static class ExternalTomcatWebServerInitializedEvent extends WebServerInitializedEvent {
        
        private final ServletWebServerApplicationContext applicationContext;
        
        public ExternalTomcatWebServerInitializedEvent(ServletWebServerApplicationContext source, int port) {
            super(createWebServer(source, port));
            this.applicationContext = source;
        }
        
        @Override
        public ServletWebServerApplicationContext getApplicationContext() {
            return applicationContext;
        }
        
        private static org.springframework.boot.web.server.WebServer createWebServer(
                ServletWebServerApplicationContext context, int port) {
            // 创建一个简单的WebServer实现用于事件发布
            return new org.springframework.boot.web.server.WebServer() {
                @Override
                public void start() {
                    // 外部Tomcat已经启动，这里不需要做任何操作
                }

                @Override
                public void stop() {
                    // 外部Tomcat的停止不由Spring管理
                }

                @Override
                public int getPort() {
                    return port;
                }
            };
        }
    }
}
