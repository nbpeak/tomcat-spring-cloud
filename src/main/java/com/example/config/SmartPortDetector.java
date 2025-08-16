package com.example.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import java.io.File;

/**
 * 智能端口检测器
 * 尝试从多个来源自动检测Tomcat端口
 */
@Component
public class SmartPortDetector {

    private static final Logger logger = LoggerFactory.getLogger(SmartPortDetector.class);

    @Value("${microservice.server.port:0}")
    private int configuredPort;

    private Integer detectedPort = null;

    @EventListener
    public void detectPortOnStartup(ApplicationReadyEvent event) {
        logger.debug("Starting microservice port detection, configured port: {}", 
                    configuredPort > 0 ? configuredPort : "not configured");
        
        int finalPort = detectPort();
        this.detectedPort = finalPort;
        
        if (configuredPort > 0 && finalPort != configuredPort) {
            logger.warn("Detected port [{}] differs from configured port [{}], check configuration", 
                       finalPort, configuredPort);
        } else {
            logger.info("Microservice port resolved to: {}", finalPort);
        }
    }

    /**
     * 智能检测端口的主方法
     */
    public int detectPort() {
        // Priority 1: 检查Spring的server.port配置
        String serverPort = System.getProperty("server.port");
        if (serverPort != null && !serverPort.isEmpty()) {
            try {
                int port = Integer.parseInt(serverPort);
                if (port > 0) {
                    logger.debug("Using server.port configuration: {}", port);
                    return port;
                }
            } catch (NumberFormatException e) {
                logger.warn("Invalid server.port configuration: {}", serverPort);
            }
        }

        // Priority 2: Configured microservice port
        if (configuredPort > 0) {
            logger.debug("Using configured microservice port: {}", configuredPort);
            return configuredPort;
        }

        // Priority 3: Parse from Tomcat server.xml
        logger.debug("No port configured, attempting to parse from Tomcat server.xml");
        int xmlPort = detectPortFromServerXml();
        if (xmlPort > 0) {
            logger.info("Detected port from server.xml: {}", xmlPort);
            return xmlPort;
        }

        // Priority 4: Default fallback
        logger.warn("Unable to detect port, using default: 8080");
        return 8080;
    }

    /**
     * 从Tomcat的server.xml文件中解析端口
     */
    private int detectPortFromServerXml() {
        try {
            // 尝试从catalina.base获取server.xml路径
            String catalinaBase = System.getProperty("catalina.base");
            if (catalinaBase == null) {
                catalinaBase = System.getProperty("catalina.home");
            }
            
            if (catalinaBase != null) {
                File serverXml = new File(catalinaBase, "conf/server.xml");
                if (serverXml.exists()) {
                    logger.debug("Parsing server.xml: {}", serverXml.getAbsolutePath());
                    return parseServerXml(serverXml);
                } else {
                    logger.debug("server.xml not found: {}", serverXml.getAbsolutePath());
                }
            } else {
                logger.debug("catalina.base or catalina.home system property not found");
            }
        } catch (Exception e) {
            logger.debug("Error parsing server.xml: {}", e.getMessage());
        }
        return -1;
    }

    /**
     * 解析server.xml文件获取HTTP连接器端口
     */
    private int parseServerXml(File serverXml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(serverXml);

            // 查找HTTP Connector
            NodeList connectors = doc.getElementsByTagName("Connector");
            for (int i = 0; i < connectors.getLength(); i++) {
                Element connector = (Element) connectors.item(i);
                String protocol = connector.getAttribute("protocol");
                
                // 查找HTTP连接器（不是AJP）
                if (protocol != null && 
                    (protocol.startsWith("HTTP") || protocol.contains("Http") || protocol.isEmpty())) {
                    String portStr = connector.getAttribute("port");
                    if (portStr != null && !portStr.isEmpty()) {
                        try {
                            int port = Integer.parseInt(portStr);
                            logger.debug("Parsed HTTP port from server.xml: {} (protocol: {})", port, protocol);
                            return port;
                        } catch (NumberFormatException e) {
                            logger.debug("Invalid port format in server.xml: {}", portStr);
                        }
                    }
                }
            }
        } catch (Exception e) {
            logger.debug("Error parsing server.xml file: {}", e.getMessage());
        }
        return -1;
    }

    /**
     * 获取最终检测到的端口
     */
    public int getDetectedPort() {
        if (detectedPort != null) {
            return detectedPort;
        }
        // 如果还没有检测过，执行一次检测
        return detectPort();
    }

    /**
     * 生成端口配置建议
     */
    public String getPortConfigSuggestion() {
        int detected = detectPort();
        if (detected != configuredPort) {
            return String.format(
                "检测到Tomcat端口为%d，建议设置:\n" +
                "系统属性: -Dserver.port=%d\n" +
                "配置文件: server.port=%d",
                detected, detected, detected
            );
        }
        return "端口配置正确，无需修改";
    }
}
