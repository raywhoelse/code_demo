package com.example.configimpact.model;

import java.nio.file.Path;

/**
 * 源码中发现的一个配置直接引用点。
 *
 * @param configKey 被引用的配置 key 或配置前缀
 * @param usageType 引用类型，例如 {@code @Value} 或 {@code @ConditionalOnProperty}
 * @param className 引用所在类名；无法识别时使用占位值
 * @param memberName 引用所在字段或成员名；无法识别时使用占位值
 * @param file 引用所在源码文件路径
 * @param line 引用所在行号
 * @param evidence 证据文本，用于报告展示和人工复核
 */
public record DirectUsage(
        String configKey,
        UsageType usageType,
        String className,
        String memberName,
        Path file,
        int line,
        String evidence
) {
}
