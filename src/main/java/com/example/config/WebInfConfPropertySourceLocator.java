package com.example.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.cloud.bootstrap.config.PropertySourceLocator;
import org.springframework.core.env.CompositePropertySource;
import org.springframework.core.env.Environment;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.util.StringUtils;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * WEB-INF/conf 配置文件定位器
 * 
 * 实现Spring Cloud的PropertySourceLocator接口，
 * 在Bootstrap阶段自动加载WEB-INF/conf目录下的所有.yml配置文件
 * 
 * 这是Spring Cloud推荐的配置扩展方式
 */
public class WebInfConfPropertySourceLocator implements PropertySourceLocator {

    private static final Logger logger = LoggerFactory.getLogger(WebInfConfPropertySourceLocator.class);

    @Override
    public PropertySource<?> locate(Environment environment) {
        logger.debug("Loading configuration from WEB-INF/conf directory");
        
        CompositePropertySource composite = new CompositePropertySource("webinf-conf");
        
        // 优先级1: 检测并设置端口配置
        PropertySource<?> portSource = detectAndSetPortConfiguration(environment);
        if (portSource != null) {
            composite.addPropertySource(portSource);
        }
        
        // 优先级2: 检测并设置IP地址配置
        PropertySource<?> ipSource = detectAndSetIpConfiguration();
        if (ipSource != null) {
            composite.addPropertySource(ipSource);
        }
        
        YamlPropertySourceLoader loader = new YamlPropertySourceLoader();
        
        List<Resource> allResources = new ArrayList<>();
        
        // 方法1: 尝试直接从classpath加载（开发环境/IDE中有效）
        allResources.addAll(loadFromClasspath());
        
        // 方法2: 尝试从WEB-INF目录加载（WAR部署环境）
        allResources.addAll(loadFromWebInf());
        
        // 方法3: 特定文件直接加载（确保关键配置能被找到）
        allResources.addAll(loadSpecificFiles());

        // 去重并排序（按文件名）
        allResources = allResources.stream()
            .distinct()
            .sorted((r1, r2) -> {
                try {
                    String name1 = r1.getFilename();
                    String name2 = r2.getFilename();
                    return name1 != null && name2 != null ? name1.compareTo(name2) : 0;
                } catch (Exception e) {
                    return 0;
                }
            })
            .collect(ArrayList::new, (list, item) -> list.add(item), ArrayList::addAll);

        int loadedCount = 0;
        
        // 加载每个配置文件
        for (Resource resource : allResources) {
            try {
                if (resource.exists() && resource.isReadable()) {
                    String filename = resource.getFilename();
                    logger.debug("Loading configuration file: {} from {}", filename, resource.getDescription());
                    
                    List<PropertySource<?>> propertySources = loader.load(
                        "webinf-conf-" + filename.replaceAll("\\.(yml|yaml)$", ""), 
                        resource
                    );
                    
                    for (PropertySource<?> propertySource : propertySources) {
                        composite.addPropertySource(propertySource);
                        logger.debug("Loaded property source: {} from {}", propertySource.getName(), filename);
                        
                        // Log registry configuration separately
                        if (filename != null && filename.contains("registry")) {
                            logger.info("Service registry configuration loaded from: {}", filename);
                        }
                    }
                    loadedCount++;
                }
            } catch (IOException e) {
                logger.error("Failed to load configuration file {}: {}", resource.getDescription(), e.getMessage());
            }
        }

        if (loadedCount > 0) {
            logger.info("Successfully loaded {} configuration files from WEB-INF/conf", loadedCount);
            return composite;
        } else {
            logger.warn("No configuration files found in WEB-INF/conf directory");
            logger.debug("Place .yml configuration files in src/main/webapp/WEB-INF/conf/ directory");
            return null;
        }
    }
    
    /**
     * 从classpath加载配置文件（开发环境）
     */
    private List<Resource> loadFromClasspath() {
        List<Resource> resources = new ArrayList<>();
        ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        
        String[] patterns = {
            "classpath:WEB-INF/conf/*.yml",
            "classpath:WEB-INF/conf/*.yaml"
        };
        
        for (String pattern : patterns) {
            try {
                Resource[] found = resolver.getResources(pattern);
                if (found.length > 0) {
                    logger.debug("Found {} configuration files from classpath pattern: {}", found.length, pattern);
                    resources.addAll(Arrays.asList(found));
                }
            } catch (IOException e) {
                logger.debug("Classpath search failed for pattern {}: {}", pattern, e.getMessage());
            }
        }
        return resources;
    }
    
    /**
     * 从WEB-INF目录加载配置文件（WAR部署环境）
     */
    private List<Resource> loadFromWebInf() {
        List<Resource> resources = new ArrayList<>();
        
        try {
            // 尝试获取WEB-INF的实际路径
            ClassPathResource webInfResource = new ClassPathResource("/");
            URL rootUrl = webInfResource.getURL();
            logger.debug("Classpath root URL: {}", rootUrl);
            
            // Check if running in WAR environment
            String rootPath = rootUrl.getPath();
            if (rootPath.contains("WEB-INF/classes")) {
                // In WAR environment, WEB-INF is parent of classes directory
                String webInfPath = rootPath.substring(0, rootPath.lastIndexOf("WEB-INF/classes")) + "WEB-INF";
                File confDir = new File(webInfPath, "conf");
                
                if (confDir.exists() && confDir.isDirectory()) {
                    logger.debug("Found WEB-INF/conf directory: {}", confDir.getAbsolutePath());
                    
                    File[] ymlFiles = confDir.listFiles((dir, name) -> 
                        name.endsWith(".yml") || name.endsWith(".yaml"));
                    
                    if (ymlFiles != null) {
                        for (File file : ymlFiles) {
                            try {
                                // Create a readable Resource for the file
                                Resource resource = new org.springframework.core.io.FileSystemResource(file);
                                resources.add(resource);
                                logger.debug("Added WEB-INF configuration file: {}", file.getName());
                            } catch (Exception e) {
                                logger.warn("Failed to load WEB-INF configuration file {}: {}", file.getName(), e.getMessage());
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            logger.debug("WEB-INF loading method failed: {}", e.getMessage());
        }
        
        return resources;
    }
    
    /**
     * 加载特定的关键配置文件
     */
    private List<Resource> loadSpecificFiles() {
        List<Resource> resources = new ArrayList<>();
        String[] specificFiles = {"registry.yml", "database.yml", "cache.yml"};
        
        for (String filename : specificFiles) {
            try {
                // 尝试多种路径
                String[] paths = {
                    "WEB-INF/conf/" + filename,
                    "conf/" + filename,
                    filename
                };
                
                for (String path : paths) {
                    ClassPathResource resource = new ClassPathResource(path);
                    if (resource.exists()) {
                        resources.add(resource);
                        logger.debug("Loaded specific configuration file: {}", path);
                        break; // Found, break inner loop
                    }
                }
            } catch (Exception e) {
                logger.debug("Failed to load specific file {}: {}", filename, e.getMessage());
            }
        }
        
        return resources;
    }
    
    /**
     * 检测并设置端口配置
     */
    private PropertySource<?> detectAndSetPortConfiguration(Environment environment) {
        try {
            // 1. 从Environment中检查是否已经配置了server.port
            String configuredPort = environment.getProperty("server.port");
            
            if (configuredPort != null && !configuredPort.isEmpty()) {
                try {
                    int port = Integer.parseInt(configuredPort);
                    if (port > 0) {
                        logger.info("Using existing server.port configuration: {}", port);
                        
                        // 创建PropertySource确保Zookeeper配置也能获取到端口
                        java.util.Map<String, Object> portMap = new java.util.HashMap<>();
                        portMap.put("spring.cloud.zookeeper.discovery.instance-port", port);
                        
                        return new MapPropertySource("existing-server-port", portMap);
                    }
                } catch (NumberFormatException e) {
                    logger.warn("Invalid server.port configuration: {}", configuredPort);
                }
            }
            
            // 2. 如果没有配置，则自动检测端口
            int detectedPort = detectPortFromTomcat();
            
            if (detectedPort > 0) {
                logger.info("Auto-detected Tomcat port: {}", detectedPort);
                
                // 设置系统属性
                System.setProperty("server.port", String.valueOf(detectedPort));
                
                // 创建PropertySource
                java.util.Map<String, Object> portMap = new java.util.HashMap<>();
                portMap.put("server.port", detectedPort);
                portMap.put("spring.cloud.zookeeper.discovery.instance-port", detectedPort);
                
                return new MapPropertySource("auto-detected-port", portMap);
            }
        } catch (Exception e) {
            logger.warn("Failed to detect port configuration: {}", e.getMessage());
        }
        return null;
    }
    

    
    /**
     * 检测并设置IP地址配置
     */
    private PropertySource<?> detectAndSetIpConfiguration() {
        try {
            String detectedIp = detectLocalIpAddress();
            
            if (detectedIp != null && !detectedIp.equals("127.0.0.1")) {
                logger.info("Auto-detected IP address: {}", detectedIp);
                
                // 设置系统属性
                System.setProperty("DETECTED_HOST_IP", detectedIp);
                
                // 创建PropertySource
                java.util.Map<String, Object> ipMap = new java.util.HashMap<>();
                ipMap.put("spring.cloud.zookeeper.discovery.instance-ip-address", detectedIp);
                
                return new MapPropertySource("auto-detected-ip", ipMap);
            }
        } catch (Exception e) {
            logger.warn("Failed to detect IP configuration: {}", e.getMessage());
        }
        return null;
    }
    
    /**
     * 从Tomcat检测端口
     */
    private int detectPortFromTomcat() {
        // 从Tomcat server.xml解析端口
        logger.debug("Attempting to parse port from Tomcat server.xml");
        int xmlPort = detectPortFromServerXml();
        if (xmlPort > 0) {
            logger.info("Detected port from server.xml: {}", xmlPort);
            return xmlPort;
        }

        // 默认端口
        logger.debug("Using default port: 8080");
        return 8080;
    }
    
    /**
     * 从Tomcat的server.xml文件中解析端口
     */
    private int detectPortFromServerXml() {
        try {
            String catalinaBase = System.getProperty("catalina.base");
            if (catalinaBase == null) {
                catalinaBase = System.getProperty("catalina.home");
            }
            
            if (catalinaBase != null) {
                File serverXml = new File(catalinaBase, "conf/server.xml");
                if (serverXml.exists()) {
                    logger.debug("Parsing server.xml: {}", serverXml.getAbsolutePath());
                    return parseServerXml(serverXml);
                }
            }
        } catch (Exception e) {
            logger.debug("Error parsing server.xml: {}", e.getMessage());
        }
        return -1;
    }
    
    /**
     * 解析server.xml文件获取HTTP端口
     */
    private int parseServerXml(File serverXml) {
        try {
            javax.xml.parsers.DocumentBuilderFactory factory = javax.xml.parsers.DocumentBuilderFactory.newInstance();
            javax.xml.parsers.DocumentBuilder builder = factory.newDocumentBuilder();
            org.w3c.dom.Document doc = builder.parse(serverXml);
            
            org.w3c.dom.NodeList connectors = doc.getElementsByTagName("Connector");
            for (int i = 0; i < connectors.getLength(); i++) {
                org.w3c.dom.Element connector = (org.w3c.dom.Element) connectors.item(i);
                String protocol = connector.getAttribute("protocol");
                
                // 查找HTTP连接器
                if (protocol != null && 
                    (protocol.startsWith("HTTP") || protocol.contains("Http") || protocol.isEmpty())) {
                    String portStr = connector.getAttribute("port");
                    if (portStr != null && !portStr.isEmpty()) {
                        try {
                            int port = Integer.parseInt(portStr);
                            logger.debug("Found HTTP port in server.xml: {} (protocol: {})", port, protocol);
                            return port;
                        } catch (NumberFormatException e) {
                            logger.debug("Invalid port in server.xml: {}", portStr);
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
     * 检测本地IP地址
     */
    private String detectLocalIpAddress() {
        try {
            // 优先查找非回环的网络接口
            java.util.Enumeration<java.net.NetworkInterface> networkInterfaces = 
                java.net.NetworkInterface.getNetworkInterfaces();
            
            while (networkInterfaces.hasMoreElements()) {
                java.net.NetworkInterface networkInterface = networkInterfaces.nextElement();
                
                // 跳过回环和未启用的接口
                if (networkInterface.isLoopback() || !networkInterface.isUp()) {
                    continue;
                }
                
                // 跳过虚拟接口（Docker, VMware等）
                String name = networkInterface.getName().toLowerCase();
                if (name.contains("docker") || name.contains("veth") || 
                    name.contains("br-") || name.contains("virbr")) {
                    continue;
                }
                
                java.util.Enumeration<java.net.InetAddress> addresses = networkInterface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    java.net.InetAddress address = addresses.nextElement();
                    
                    // 只要IPv4地址，排除回环和链路本地地址
                    if (address instanceof java.net.Inet4Address && 
                        !address.isLoopbackAddress() && 
                        !address.isLinkLocalAddress()) {
                        
                        String ip = address.getHostAddress();
                        logger.debug("Found IP address: {} on interface: {}", ip, networkInterface.getName());
                        return ip;
                    }
                }
            }
            
        } catch (Exception e) {
            logger.warn("Failed to detect local IP address", e);
        }
        
        return null;
    }
}
