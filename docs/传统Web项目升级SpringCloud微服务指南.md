# 传统Tomcat Web项目升级Spring Cloud微服务完整指南

> 本文档记录了从传统Tomcat Web项目逐步升级到Spring Cloud微服务的完整过程，包括技术选型、实现细节、注意事项和核心原理。

## 目录

1. [项目背景与目标](#项目背景与目标)
2. [升级路线图](#升级路线图)
3. [第一阶段：传统Web → Spring MVC](#第一阶段传统web--spring-mvc)
4. [第二阶段：Spring MVC → Spring Boot](#第二阶段spring-mvc--spring-boot)
5. [第三阶段：Spring Boot → Spring Cloud](#第三阶段spring-boot--spring-cloud)
6. [核心技术原理](#核心技术原理)
7. [关键问题与解决方案](#关键问题与解决方案)
8. [最佳实践总结](#最佳实践总结)

---

## 项目背景与目标

### 起始状态
- **技术栈**: 传统Servlet + JSP + jQuery AJAX
- **部署方式**: 外部Tomcat WAR包部署
- **架构**: 单体应用，前后端分离

### 目标状态
- **技术栈**: Spring Cloud微服务 + Zookeeper服务注册
- **部署方式**: 保持外部Tomcat WAR包部署
- **架构**: 微服务架构，支持服务发现与注册

### 核心约束
- ✅ **保持外部Tomcat部署方式**
- ✅ **前端jQuery AJAX不变**
- ✅ **平滑升级，最小化改动**

---

## 升级路线图

```
传统Servlet Web
       ↓
   Spring MVC
       ↓
   Spring Boot
       ↓
   Spring Cloud
```

---

## 第一阶段：传统Web → Spring MVC

### 1.1 添加Spring MVC依赖

```xml
<!-- Spring MVC核心依赖 -->
<dependency>
    <groupId>org.springframework</groupId>
    <artifactId>spring-webmvc</artifactId>
    <version>5.3.15</version>
</dependency>
<dependency>
    <groupId>org.springframework</groupId>
    <artifactId>spring-context</artifactId>
    <version>5.3.15</version>
</dependency>
```

### 1.2 配置DispatcherServlet

**web.xml配置**：
```xml
<servlet>
    <servlet-name>springmvc</servlet-name>
    <servlet-class>org.springframework.web.servlet.DispatcherServlet</servlet-class>
    <init-param>
        <param-name>contextConfigLocation</param-name>
        <param-value>classpath:spring-mvc.xml</param-value>
    </init-param>
    <load-on-startup>1</load-on-startup>
</servlet>
<servlet-mapping>
    <servlet-name>springmvc</servlet-name>
    <url-pattern>/api/*</url-pattern>
</servlet-mapping>
```

### 1.3 创建Controller

```java
@RestController
@RequestMapping("/api/user")
@CrossOrigin(origins = "*")
public class UserController {
    
    @GetMapping("/list")
    public ResponseEntity<ApiResponse<List<User>>> getUsers() {
        // 业务逻辑
        return ResponseEntity.ok(ApiResponse.success(users));
    }
}
```

### 1.4 关键注意事项

- **URL映射**: DispatcherServlet映射到`/api/*`，避免与静态资源冲突
- **CORS配置**: 添加跨域支持，确保前端AJAX请求正常
- **响应格式**: 保持与前端约定的JSON格式不变

---

## 第二阶段：Spring MVC → Spring Boot

### 2.1 添加Spring Boot依赖

```xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>2.5.8</version>
    <relativePath/>
</parent>

<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-tomcat</artifactId>
        <scope>provided</scope>
    </dependency>
</dependencies>
```

### 2.2 创建Spring Boot启动类

```java
@SpringBootApplication
@ImportResource("classpath:applicationContext.xml") // 支持传统XML配置
public class WebappProjectApplication extends SpringBootServletInitializer {
    
    public static void main(String[] args) {
        SpringApplication.run(WebappProjectApplication.class, args);
    }
    
    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(WebappProjectApplication.class);
    }
}
```

### 2.3 关键配置调整

**application.yml**：
```yaml
spring:
  main:
    web-application-type: servlet
    allow-bean-definition-overriding: false

management:
  endpoints:
    web:
      exposure:
        include: health,info
  endpoint:
    health:
      show-details: always
```

### 2.4 支持传统XML配置

为了兼容现有的Spring XML配置，使用`@ImportResource`注解：

```java
@ImportResource("classpath:applicationContext.xml")
```

**applicationContext.xml示例**：
```xml
<?xml version="1.0" encoding="UTF-8"?>
<beans xmlns="http://www.springframework.org/schema/beans"
       xmlns:context="http://www.springframework.org/schema/context"
       xmlns:aop="http://www.springframework.org/schema/aop">
    
    <!-- 传统Bean定义 -->
    <bean id="loggingService" class="com.example.xml.LoggingService"/>
    
    <!-- AOP配置 -->
    <aop:aspectj-autoproxy/>
    
    <!-- 组件扫描（排除XML定义的Bean） -->
    <context:component-scan base-package="com.example">
        <context:exclude-filter type="assignable" expression="com.example.xml.LoggingService"/>
    </context:component-scan>
</beans>
```

---

## 第三阶段：Spring Boot → Spring Cloud

### 3.1 添加Spring Cloud依赖

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-dependencies</artifactId>
            <version>2020.0.6</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>

<dependencies>
    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-boot-starter-actuator</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-bootstrap</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-zookeeper-discovery</artifactId>
    </dependency>
</dependencies>
```

### 3.2 启用服务发现

```java
@SpringBootApplication
@EnableDiscoveryClient
@ImportResource("classpath:applicationContext.xml")
public class WebappProjectApplication extends SpringBootServletInitializer {
    // ... 代码同上
}
```

### 3.3 服务注册配置

**bootstrap.yml**：
```yaml
spring:
  application:
    name: user-management-service  # 全局服务名定义
```

**registry.yml** (WEB-INF/conf/目录下)：
```yaml
spring:
  cloud:
    zookeeper:
      connect-string: 10.10.10.1:2181
      
      discovery:
        enabled: true
        prefer-ip-address: true
        register: true
        service-name: ${spring.application.name}
        root: /services
        
        # 自动IP和端口配置
        instance-ip-address: ${CUSTOM_HOST:${DETECTED_HOST_IP:}}
        instance-port: ${CUSTOM_PORT:${server.port}}
        instance-id: ${CUSTOM_HOST:${DETECTED_HOST_IP:127.0.0.1}}:${CUSTOM_PORT:${server.port}}
        
        metadata:
          version: ${SERVICE_VERSION:1.0.0}
          description: "用户管理微服务"
          deployment: "external-tomcat"
          framework: "Spring Boot + Spring Cloud"
          
      config:
        enabled: false  # 禁用配置中心，仅使用服务发现
    
    discovery:
      enabled: true
    
    # IP地址自动检测配置
    inetutils:
      preferred-networks:
        - 192.168
        - 10.0
        - 172.16
      ignored-interfaces:
        - docker0
        - veth.*
        - lo
        - br-.*
      use-only-site-local-interfaces: false
      timeout-seconds: 1
```

---

## 核心技术原理

### 4.1 Spring Cloud Bootstrap机制

Spring Cloud在启动时有特殊的Bootstrap阶段：

```
Bootstrap Context (父)
    ↓
Application Context (子)
```

**关键点**：
- Bootstrap Context先启动，加载`bootstrap.yml`
- 用于加载外部配置、服务注册等基础设施
- Application Context后启动，加载`application.yml`

### 4.2 外部Tomcat部署的挑战

**核心问题**: Spring Cloud的自动服务注册依赖于`WebServerInitializedEvent`事件，但外部Tomcat不会触发此事件。

**解决方案**: 手动触发事件机制

```java
@Component
public class ExternalTomcatServiceRegistrationTrigger implements ApplicationListener<ApplicationReadyEvent> {
    
    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        if (isRunningInExternalTomcat()) {
            // 手动触发WebServerInitializedEvent
            triggerWebServerInitializedEvent();
        }
    }
}
```

### 4.3 配置加载机制

实现`PropertySourceLocator`接口，在Bootstrap阶段自动加载配置：

```java
public class WebInfConfPropertySourceLocator implements PropertySourceLocator {
    
    @Override
    public PropertySource<?> locate(Environment environment) {
        // 1. 自动检测IP和端口
        // 2. 加载WEB-INF/conf目录下的配置文件
        // 3. 返回CompositePropertySource
    }
}
```

**注册方式**：
```properties
# META-INF/spring.factories
org.springframework.cloud.bootstrap.BootstrapConfiguration=\
com.example.config.WebInfConfPropertySourceLocator
```

---

## 关键问题与解决方案

### 5.1 服务注册失败

**问题**: 外部Tomcat环境下，Spring Cloud无法自动注册服务

**原因**: 缺少`WebServerInitializedEvent`事件触发

**解决方案**: 
1. 检测外部Tomcat环境
2. 手动创建并发布`WebServerInitializedEvent`
3. 触发Spring Cloud的服务注册机制

### 5.2 IP地址获取错误

**问题**: 注册的IP为`127.0.0.1`或UUID

**原因**: Spring Cloud InetUtils配置不当或IP检测失败

**解决方案**:
```java
private String detectLocalIpAddress() {
    // 1. 排除回环、虚拟接口
    // 2. 优先选择公网IP
    // 3. 其次选择私网IP
    // 4. 设置为系统属性供配置使用
}
```

### 5.3 端口检测失败

**问题**: 注册的端口为0或错误端口

**原因**: 无法获取外部Tomcat的实际端口

**解决方案**:
```java
private PropertySource<?> detectAndSetPortConfiguration(Environment environment) {
    // 1. 优先使用配置文件中的server.port
    // 2. 其次解析Tomcat的server.xml
    // 3. 最后使用默认端口8080
}
```

### 5.4 配置文件读取问题

**问题**: WAR包中的`WEB-INF/conf`配置文件无法读取

**原因**: `ClassPathResource`在WAR环境下路径解析问题

**解决方案**:
```java
// 使用FileSystemResource而不是ClassPathResource
List<Resource> allResources = new ArrayList<>();
allResources.addAll(loadFromClasspath());  // 开发环境
allResources.addAll(loadFromWebInf());     // WAR环境
```

### 5.5 Bean定义冲突

**问题**: `BeanDefinitionOverrideException`

**原因**: XML配置和注解配置定义了相同的Bean

**解决方案**:
```xml
<!-- 在XML扫描中排除已定义的Bean -->
<context:component-scan base-package="com.example">
    <context:exclude-filter type="assignable" expression="com.example.xml.LoggingService"/>
</context:component-scan>
```

---

## 最佳实践总结

### 6.1 配置管理

1. **分层配置**:
   - `bootstrap.yml`: 服务名等基础配置
   - `application.yml`: 应用配置
   - `registry.yml`: 服务注册专用配置

2. **环境变量支持**:
   ```yaml
   instance-ip-address: ${CUSTOM_HOST:${DETECTED_HOST_IP:}}
   instance-port: ${CUSTOM_PORT:${server.port}}
   ```

3. **配置优先级**:
   ```
   环境变量 > 系统属性 > 配置文件 > 自动检测 > 默认值
   ```

### 6.2 服务注册策略

1. **双重保障**:
   - 自动触发机制 (主要)
   - 手动注册机制 (备用，可禁用)

2. **健康检查**:
   ```yaml
   management:
     endpoints:
       web:
         exposure:
           include: health,info
   ```

3. **元数据丰富**:
   ```yaml
   metadata:
     version: ${SERVICE_VERSION:1.0.0}
     deployment: "external-tomcat"
     framework: "Spring Boot + Spring Cloud"
   ```

### 6.3 兼容性考虑

1. **保持外部Tomcat部署**:
   - 使用`SpringBootServletInitializer`
   - 设置`tomcat-starter`为`provided`

2. **支持传统配置**:
   - 使用`@ImportResource`加载XML配置
   - 避免Bean定义冲突

3. **前端兼容**:
   - 保持API路径不变 (`/api/*`)
   - 维持响应格式一致

### 6.4 调试与监控

1. **调试日志**:
   ```java
   private void debugCurrentConfiguration() {
       logger.info("=== Configuration Debug ===");
       logger.info("instance-ip-address: {}", environment.getProperty("..."));
       // ...
   }
   ```

2. **健康检查端点**:
   ```
   GET /actuator/health
   GET /actuator/info
   ```

3. **服务信息接口**:
   ```java
   @GetMapping("/service-info")
   public Map<String, Object> getServiceInfo() {
       // 返回服务注册信息
   }
   ```

---

## 总结

通过上述三个阶段的升级，成功将传统Tomcat Web项目升级为Spring Cloud微服务，主要成果：

✅ **技术栈现代化**: Servlet → Spring MVC → Spring Boot → Spring Cloud  
✅ **保持部署方式**: 继续使用外部Tomcat WAR包部署  
✅ **实现服务治理**: 支持服务注册、发现、健康检查  
✅ **配置灵活性**: 支持多种配置方式和环境变量  
✅ **向前兼容**: 前端代码无需修改，API保持一致  

### 关键技术突破

1. **外部Tomcat服务注册**: 通过手动触发`WebServerInitializedEvent`解决
2. **智能配置检测**: 自动检测IP和端口，支持多种配置源
3. **Bootstrap配置扩展**: 实现`PropertySourceLocator`自动加载配置
4. **传统配置兼容**: 支持XML配置与Spring Boot注解配置并存

这个升级方案为传统企业应用向微服务架构迁移提供了一个可行的路径，既实现了技术升级，又保持了部署和运维习惯的连续性。
