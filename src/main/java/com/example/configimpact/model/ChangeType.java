package com.example.configimpact.model;

/**
 * 配置项变更类型。
 */
public enum ChangeType {
    /**
     * 新配置文件中存在，旧配置文件中不存在。
     */
    ADDED,
    /**
     * 新旧配置文件都存在，但值发生变化。
     */
    MODIFIED,
    /**
     * 旧配置文件中存在，新配置文件中不存在。
     */
    REMOVED
}
