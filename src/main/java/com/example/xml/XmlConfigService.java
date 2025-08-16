package com.example.xml;

/**
 * XML配置服务类 - 演示依赖注入
 */
public class XmlConfigService {
    
    private AppConfig appConfig;
    private DataSourceConfig dataSourceConfig;
    
    public XmlConfigService() {}
    
    /**
     * 获取应用信息
     */
    public String getAppInfo() {
        if (appConfig != null) {
            return String.format("应用名称: %s, 版本: %s, 作者: %s", 
                    appConfig.getAppName(), appConfig.getVersion(), appConfig.getAuthor());
        }
        return "应用配置未找到";
    }
    
    /**
     * 获取数据源信息
     */
    public String getDataSourceInfo() {
        if (dataSourceConfig != null) {
            return String.format("数据库URL: %s, 最大连接数: %d, 最大空闲数: %d", 
                    dataSourceConfig.getUrl(), dataSourceConfig.getMaxActive(), dataSourceConfig.getMaxIdle());
        }
        return "数据源配置未找到";
    }
    
    /**
     * 检查配置是否正确加载
     */
    public boolean isConfigLoaded() {
        return appConfig != null && dataSourceConfig != null;
    }
    
    // Setter方法用于XML依赖注入
    public void setAppConfig(AppConfig appConfig) {
        this.appConfig = appConfig;
    }
    
    public void setDataSourceConfig(DataSourceConfig dataSourceConfig) {
        this.dataSourceConfig = dataSourceConfig;
    }
    
    // Getter方法
    public AppConfig getAppConfig() {
        return appConfig;
    }
    
    public DataSourceConfig getDataSourceConfig() {
        return dataSourceConfig;
    }
}
