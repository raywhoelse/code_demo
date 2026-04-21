package com.example.configimpact.model;

/**
 * 单个配置 key 的变更记录。
 *
 * @param key 配置 key，例如 {@code payment.enabled}
 * @param oldValue 旧配置值；新增配置时为 {@code null}
 * @param newValue 新配置值；删除配置时为 {@code null}
 * @param changeType 新增、修改或删除
 * @param oldFile 旧配置文件路径
 * @param newFile 新配置文件路径
 */
public record ConfigChange(
        String key,
        String oldValue,
        String newValue,
        ChangeType changeType,
        String oldFile,
        String newFile
) {
}
