package com.example.config;

import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.x.discovery.ServiceDiscovery;
import org.apache.curator.x.discovery.ServiceDiscoveryBuilder;
import org.apache.curator.x.discovery.ServiceInstance;
import org.apache.curator.x.discovery.details.JsonInstanceSerializer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.cloud.commons.util.InetUtils;
import org.springframework.cloud.zookeeper.discovery.ZookeeperDiscoveryProperties;
import org.springframework.cloud.zookeeper.discovery.ZookeeperInstance;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.PreDestroy;
import java.util.HashMap;
import java.util.Map;

/**
 * WAR部署模式下的Zookeeper服务注册配置
 * 专门处理外部Tomcat部署时的服务注册问题
 */
// @Configuration  // 暂时禁用手动注册，测试WebServerInitializedEvent触发机制
public class ZookeeperWarDeploymentConfig {

    private static final Logger logger = LoggerFactory.getLogger(ZookeeperWarDeploymentConfig.class);

    @Value("${spring.application.name}")
    private String serviceName;

    @Value("${spring.cloud.zookeeper.discovery.root:/services}")
    private String discoveryRoot;

    @Autowired
    private CuratorFramework curatorFramework;

    @Autowired
    private SmartPortDetector portDetector;
    
    @Autowired
    private InetUtils inetUtils;
    
    @Autowired
    private ZookeeperDiscoveryProperties discoveryProperties;

    private ServiceDiscovery<ZookeeperInstance> serviceDiscovery;
    private ServiceInstance<ZookeeperInstance> serviceInstance;

    @EventListener
    public void onApplicationReady(ApplicationReadyEvent event) {
        logger.info("Registering service to Zookeeper in WAR deployment mode");
        
        try {
            // Get IP address and port using Spring Cloud standard approach
            String instanceHost = getServiceHost();
            int instancePort = getServicePort();
            
            logger.info("Service registration details - Host: {}, Port: {}", instanceHost, instancePort);
            
            // 创建服务发现实例
            serviceDiscovery = ServiceDiscoveryBuilder.builder(ZookeeperInstance.class)
                    .client(curatorFramework)
                    .basePath(discoveryRoot)
                    .serializer(new JsonInstanceSerializer<>(ZookeeperInstance.class))
                    .build();
            
            serviceDiscovery.start();
            
            // Create service instance metadata
            Map<String, String> metadata = new HashMap<>();
            metadata.put("version", "1.0.0");
            metadata.put("description", "User management microservice - WAR deployment");
            metadata.put("deployment", "external-tomcat");
            metadata.put("microservice-ip", instanceHost);
            metadata.put("microservice-port", String.valueOf(instancePort));
            metadata.put("framework", "Spring Boot + Spring Cloud");
            
            // 创建Zookeeper实例
            ZookeeperInstance zkInstance = new ZookeeperInstance(
                getSimpleInstanceId(instanceHost, instancePort), 
                serviceName, 
                metadata
            );
            
            // 创建服务实例
            serviceInstance = ServiceInstance.<ZookeeperInstance>builder()
                    .name(serviceName)
                    .id(getSimpleInstanceId(instanceHost, instancePort))
                    .address(instanceHost)
                    .port(instancePort)
                    .payload(zkInstance)
                    .build();
            
            // 注册服务
            serviceDiscovery.registerService(serviceInstance);
            
            logger.info("Service registration completed successfully");
            logger.debug("Service details - Name: {}, InstanceId: {}, ZK path: {}/{}", 
                        serviceName, getSimpleInstanceId(instanceHost, instancePort), 
                        discoveryRoot, serviceName);
            
        } catch (Exception e) {
            logger.error("Service registration failed in WAR deployment mode", e);
        }
    }
    
    /**
     * 使用Spring Cloud标准方式获取服务主机地址
     * 兼容标准Spring Cloud配置：优先使用配置的instance-host
     */
    private String getServiceHost() {
        try {
            // 使用Spring Cloud标准方法获取主机地址
            // getInstanceHost()内部会根据prefer-ip-address设置自动选择instance-ip-address或instance-host
            String configuredHost = discoveryProperties.getInstanceHost();
            if (configuredHost != null && !configuredHost.trim().isEmpty()) {
                logger.debug("Using configured Spring Cloud host address: {}", configuredHost);
                return configuredHost;
            }
            
            // Use Spring Cloud InetUtils for automatic IP detection
            InetUtils.HostInfo hostInfo = inetUtils.findFirstNonLoopbackHostInfo();
            String hostAddress = hostInfo.getIpAddress();
            
            logger.debug("Using Spring Cloud auto-detected IP address: {}", hostAddress);
            logger.debug("Host info - IP: {}, Hostname: {}", hostInfo.getIpAddress(), hostInfo.getHostname());
            
            return hostAddress;
        } catch (Exception e) {
            logger.error("Failed to get host address, using 127.0.0.1", e);
            return "127.0.0.1";
        }
    }
    
    /**
     * 获取服务端口
     * 优先级：Spring Cloud配置 > 智能检测 > 默认值
     */
    private int getServicePort() {
        // Priority 1: Use Spring Cloud configured port
        if (discoveryProperties.getInstancePort() != null && discoveryProperties.getInstancePort() > 0) {
            int configPort = discoveryProperties.getInstancePort();
            logger.debug("Using Spring Cloud configured port: {}", configPort);
            return configPort;
        }
        
        // Priority 2: Use smart port detection
        int detectedPort = portDetector.getDetectedPort();
        if (detectedPort > 0) {
            logger.debug("Using smart detected port: {}", detectedPort);
            return detectedPort;
        }
        
        // Priority 3: Default fallback
        logger.warn("No configured port found, using default: 8080");
        return 8080;
    }
    

    
    private String getSimpleInstanceId(String host, int port) {
        return host + ":" + port;
    }
    

    
    @PreDestroy
    public void destroy() {
        try {
            if (serviceDiscovery != null && serviceInstance != null) {
                serviceDiscovery.unregisterService(serviceInstance);
                logger.info("WAR部署模式：服务注销成功");
            }
            if (serviceDiscovery != null) {
                serviceDiscovery.close();
            }
        } catch (Exception e) {
            logger.warn("WAR部署模式：服务注销时出现异常", e);
        }
    }
}
