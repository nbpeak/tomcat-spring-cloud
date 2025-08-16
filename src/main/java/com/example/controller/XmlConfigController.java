package com.example.controller;

import com.example.model.ApiResponse;
import com.example.xml.AppConfig;
import com.example.xml.DataSourceConfig;
import com.example.xml.LoggingService;
import com.example.xml.XmlConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * XML配置演示控制器
 */
@RestController
@RequestMapping("/api/xml")
public class XmlConfigController {
    
    // 注入XML配置的Bean
    @Autowired
    private AppConfig appConfig;
    
    @Autowired
    private DataSourceConfig dataSourceConfig;
    
    @Autowired
    private XmlConfigService xmlConfigService;
    
    @Autowired
    private LoggingService loggingService;
    
    /**
     * 获取XML配置信息
     */
    @GetMapping("/config")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getXmlConfig() {
        loggingService.logInfo("获取XML配置信息");
        
        Map<String, Object> configData = new HashMap<>();
        configData.put("appConfig", appConfig);
        configData.put("dataSourceConfig", dataSourceConfig);
        configData.put("appInfo", xmlConfigService.getAppInfo());
        configData.put("dataSourceInfo", xmlConfigService.getDataSourceInfo());
        configData.put("configLoaded", xmlConfigService.isConfigLoaded());
        
        return ResponseEntity.ok(ApiResponse.success("XML配置获取成功", configData));
    }
    
    /**
     * 测试XML配置服务
     */
    @GetMapping("/test")
    public ResponseEntity<ApiResponse<String>> testXmlConfig() {
        loggingService.logInfo("测试XML配置服务");
        
        if (xmlConfigService.isConfigLoaded()) {
            String message = "XML配置加载成功! " + xmlConfigService.getAppInfo();
            return ResponseEntity.ok(ApiResponse.success(message));
        } else {
            return ResponseEntity.ok(ApiResponse.error("XML配置加载失败"));
        }
    }
    
    /**
     * 获取应用配置
     */
    @GetMapping("/app")
    public ResponseEntity<ApiResponse<AppConfig>> getAppConfig() {
        loggingService.logInfo("获取应用配置");
        return ResponseEntity.ok(ApiResponse.success("应用配置获取成功", appConfig));
    }
    
    /**
     * 获取数据源配置
     */
    @GetMapping("/datasource")
    public ResponseEntity<ApiResponse<DataSourceConfig>> getDataSourceConfig() {
        loggingService.logInfo("获取数据源配置");
        return ResponseEntity.ok(ApiResponse.success("数据源配置获取成功", dataSourceConfig));
    }
    
    /**
     * 测试AOP日志功能
     */
    @GetMapping("/aop-test")
    public ResponseEntity<ApiResponse<String>> testAop() {
        // 这个方法会触发AOP的前置和后置通知
        loggingService.logInfo("AOP测试方法执行");
        return ResponseEntity.ok(ApiResponse.success("AOP测试完成，请查看控制台日志"));
    }
}
