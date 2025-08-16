package com.example.controller;

import com.example.model.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 微服务相关控制器
 */
@RestController
@RequestMapping("/api/microservice")
public class MicroserviceController {
    
    @Autowired
    private DiscoveryClient discoveryClient;
    
    /**
     * 获取服务信息
     */
    @GetMapping("/info")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getServiceInfo() {
        Map<String, Object> serviceInfo = new HashMap<>();
        
        try {
            // 当前服务信息
            String hostName = InetAddress.getLocalHost().getHostName();
            String hostAddress = InetAddress.getLocalHost().getHostAddress();
            
            serviceInfo.put("serviceName", "user-management-service");
            serviceInfo.put("hostName", hostName);
            serviceInfo.put("hostAddress", hostAddress);
            serviceInfo.put("description", "用户管理微服务");
            
            // 获取当前服务的实例信息
            List<ServiceInstance> instances = discoveryClient.getInstances("user-management-service");
            serviceInfo.put("instances", instances);
            serviceInfo.put("instanceCount", instances.size());
            
            return ResponseEntity.ok(ApiResponse.success("服务信息获取成功", serviceInfo));
            
        } catch (UnknownHostException e) {
            return ResponseEntity.ok(ApiResponse.error("获取服务信息失败: " + e.getMessage()));
        }
    }
    
    /**
     * 获取所有已注册的服务
     */
    @GetMapping("/services")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAllServices() {
        Map<String, Object> servicesInfo = new HashMap<>();
        
        // 获取所有服务名称
        List<String> services = discoveryClient.getServices();
        servicesInfo.put("services", services);
        servicesInfo.put("serviceCount", services.size());
        
        // 获取每个服务的实例信息
        Map<String, List<ServiceInstance>> serviceInstances = new HashMap<>();
        for (String service : services) {
            List<ServiceInstance> instances = discoveryClient.getInstances(service);
            serviceInstances.put(service, instances);
        }
        servicesInfo.put("serviceInstances", serviceInstances);
        
        return ResponseEntity.ok(ApiResponse.success("服务列表获取成功", servicesInfo));
    }
    
    /**
     * 健康检查
     */
    @GetMapping("/health")
    public ResponseEntity<ApiResponse<String>> healthCheck() {
        return ResponseEntity.ok(ApiResponse.success("微服务健康状态正常", "UP"));
    }
    
    /**
     * 获取服务发现客户端信息
     */
    @GetMapping("/discovery-info")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDiscoveryInfo() {
        Map<String, Object> discoveryInfo = new HashMap<>();
        
        discoveryInfo.put("description", discoveryClient.description());
        discoveryInfo.put("order", discoveryClient.getOrder());
        
        return ResponseEntity.ok(ApiResponse.success("服务发现信息获取成功", discoveryInfo));
    }
}
