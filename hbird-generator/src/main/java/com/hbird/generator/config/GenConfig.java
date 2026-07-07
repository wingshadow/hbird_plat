package com.hbird.generator.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.PropertySource;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 代码生成配置
 * 支持多项目包路径切换，通过 project 参数动态选择
 *
 * @author zhb
 */
@Component
@ConfigurationProperties(prefix = "gen")
@PropertySource(value = { "classpath:generator.properties" })
public class GenConfig {

    /** 作者 */
    private String author;

    /** 自动去除表前缀 */
    private boolean autoRemovePre;

    /** 表前缀（逗号分隔） */
    private String tablePrefix;

    /** 是否允许覆盖本地文件 */
    private boolean allowOverwrite;

    /** 默认权限前缀（work / iot） */
    private String defaultPermPrefix = "work";

    private String basePackage = "com.hbird";

    /**
     * 多项目包路径映射
     * key: 项目标识（如 ricp、biz、default）
     * value: 包路径（如 com.hbird.ricp.server.work）
     */
    private Map<String, String> projects = new HashMap<>();

    // ─── 方法 ──────────────────────────────────────────────

    /**
     * 根据项目标识获取包路径，未找到则返回 default
     */
    public String getPackageName(String project) {
        if (project != null && projects.containsKey(project)) {
            return projects.get(project);
        }
        return projects.getOrDefault("default", "com.hbird.system");
    }

    /** 默认包路径（向下兼容） */
    public String getPackageName() {
        return getPackageName("default");
    }

    // ─── getter / setter ───────────────────────────────────

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public boolean isAutoRemovePre() {
        return autoRemovePre;
    }

    public void setAutoRemovePre(boolean autoRemovePre) {
        this.autoRemovePre = autoRemovePre;
    }

    public String getTablePrefix() {
        return tablePrefix;
    }

    public void setTablePrefix(String tablePrefix) {
        this.tablePrefix = tablePrefix;
    }

    public boolean isAllowOverwrite() {
        return allowOverwrite;
    }

    public void setAllowOverwrite(boolean allowOverwrite) {
        this.allowOverwrite = allowOverwrite;
    }

    public String getDefaultPermPrefix() {
        return defaultPermPrefix;
    }

    public void setDefaultPermPrefix(String defaultPermPrefix) {
        this.defaultPermPrefix = defaultPermPrefix;
    }

    public Map<String, String> getProjects() {
        return projects;
    }

    public void setProjects(Map<String, String> projects) {
        this.projects = projects;
    }

    public String getBasePackage() {
        return basePackage;
    }

    public void setBasePackage(String basePackage) {
        this.basePackage = basePackage;
    }
}
