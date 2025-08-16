# Tomcat Spring Cloud 项目

> 传统Tomcat Web项目升级为Spring Cloud微服务的完整示例

## 项目概述

本项目展示了如何将传统的Tomcat Web应用逐步升级为Spring Cloud微服务，同时保持外部Tomcat WAR包部署方式。

### 技术栈

- **Spring Boot**: 2.5.8
- **Spring Cloud**: 2020.0.6
- **服务注册**: Apache Zookeeper
- **前端**: jQuery + AJAX
- **部署**: 外部Tomcat WAR包

### 核心特性

✅ **外部Tomcat部署**: 保持传统WAR包部署方式  
✅ **服务注册发现**: 基于Zookeeper的微服务治理  
✅ **智能配置**: 自动检测IP和端口，支持多种配置方式  
✅ **传统兼容**: 支持Spring XML配置与现代注解配置并存  
✅ **前端无感知**: jQuery AJAX代码无需修改  

## 快速开始

### 1. 环境要求

- JDK 8+
- Maven 3.6+
- Apache Tomcat 8.5+
- Apache Zookeeper 3.6+

### 2. 配置Zookeeper

修改 `src/main/webapp/WEB-INF/conf/registry.yml` 中的Zookeeper地址：

```yaml
spring:
  cloud:
    zookeeper:
      connect-string: your-zookeeper-host:2181
```

### 3. 构建项目

```bash
mvn clean package
```

### 4. 部署到Tomcat

将生成的 `target/webapp-project.war` 复制到Tomcat的 `webapps` 目录下，启动Tomcat。

### 5. 验证服务注册

- 访问健康检查: `http://localhost:8080/webapp-project/actuator/health`
- 查看服务信息: `http://localhost:8080/webapp-project/api/user/service-info`
- 在Zookeeper中查看注册的服务节点

## 核心功能

### API接口

- `GET /api/user/list` - 获取用户列表
- `POST /api/user` - 创建用户
- `PUT /api/user/{id}` - 更新用户
- `DELETE /api/user/{id}` - 删除用户
- `GET /api/user/health` - 健康检查
- `GET /api/user/service-info` - 服务信息

### 配置管理

项目支持多层配置：

```
bootstrap.yml          # 基础配置（服务名等）
application.yml         # 应用配置
WEB-INF/conf/          # 业务配置目录
  ├── registry.yml     # 服务注册配置
  ├── database.yml     # 数据库配置
  └── cache.yml        # 缓存配置
```

### 环境变量支持

- `CUSTOM_HOST`: 自定义注册IP地址
- `CUSTOM_PORT`: 自定义注册端口
- `SERVER_PORT`: Spring Boot端口
- `SERVICE_VERSION`: 服务版本
- `SERVICE_ZONE`: 服务区域

## 升级指南

详细的升级过程请参考：[传统Web项目升级SpringCloud微服务指南](docs/传统Web项目升级SpringCloud微服务指南.md)

## 项目结构

```
webapp-project/
├── src/main/
│   ├── java/com/example/
│   │   ├── WebappProjectApplication.java    # 启动类
│   │   ├── controller/                      # 控制器
│   │   ├── config/                          # 配置类
│   │   ├── service/                         # 服务类
│   │   └── xml/                            # XML配置相关类
│   ├── resources/
│   │   ├── bootstrap.yml                    # Bootstrap配置
│   │   ├── application.yml                  # 应用配置
│   │   ├── applicationContext.xml           # Spring XML配置
│   │   └── META-INF/spring.factories        # Spring Cloud配置
│   └── webapp/
│       ├── WEB-INF/
│       │   ├── conf/                        # 业务配置目录
│       │   └── web.xml                      # Web配置
│       ├── static/                          # 静态资源
│       └── index.html                       # 首页
├── docs/                                    # 文档
├── pom.xml                                  # Maven配置
└── README.md                                # 项目说明
```

## 关键技术点

### 1. 外部Tomcat服务注册

通过手动触发 `WebServerInitializedEvent` 事件解决外部Tomcat环境下的服务注册问题：

```java
@Component
public class ExternalTomcatServiceRegistrationTrigger 
    implements ApplicationListener<ApplicationReadyEvent> {
    // 检测外部Tomcat环境并触发服务注册
}
```

### 2. 智能配置加载

实现 `PropertySourceLocator` 在Bootstrap阶段自动加载配置：

```java
public class WebInfConfPropertySourceLocator 
    implements PropertySourceLocator {
    // 自动加载WEB-INF/conf目录下的配置文件
    // 自动检测IP和端口配置
}
```

### 3. 传统配置兼容

支持Spring XML配置与Spring Boot注解配置并存：

```java
@SpringBootApplication
@ImportResource("classpath:applicationContext.xml")
public class WebappProjectApplication extends SpringBootServletInitializer {
    // 兼容传统XML配置
}
```

## 最佳实践

1. **渐进式升级**: 从传统Web → Spring MVC → Spring Boot → Spring Cloud
2. **配置分离**: 按功能模块分离配置文件
3. **环境变量**: 支持通过环境变量覆盖配置
4. **健康检查**: 提供丰富的监控和诊断接口
5. **文档完善**: 详细记录升级过程和注意事项

## 贡献指南

欢迎提交Issue和Pull Request来改进这个项目。

## 许可证

MIT License

## 参考资源

- [Spring Cloud官方文档](https://spring.io/projects/spring-cloud)
- [Apache Zookeeper官方文档](https://zookeeper.apache.org/)
- [Spring Boot外部Tomcat部署指南](https://docs.spring.io/spring-boot/docs/current/reference/html/howto.html#howto.traditional-deployment)
