package com.example.xml;

/**
 * 日志服务类 - 用于AOP示例
 * 通过XML配置注册，不使用@Component注解
 */
public class LoggingService {
    
    /**
     * 前置通知
     */
    public void logBefore() {
        System.out.println("[XML-AOP] 方法执行前 - " + getCurrentTime());
    }
    
    /**
     * 后置通知
     */
    public void logAfter() {
        System.out.println("[XML-AOP] 方法执行后 - " + getCurrentTime());
    }
    
    /**
     * 获取当前时间
     */
    private String getCurrentTime() {
        return java.time.LocalDateTime.now().toString();
    }
    
    /**
     * 记录信息
     */
    public void logInfo(String message) {
        System.out.println("[XML-LOG] " + message + " - " + getCurrentTime());
    }
}
