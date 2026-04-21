package com.example.configimpact.model;

/**
 * 配置引用类型。
 */
public enum UsageType {
    /**
     * 通过 {@code @Value("${...}")} 注解读取配置。
     */
    VALUE_ANNOTATION,
    /**
     * 通过 {@code @ConfigurationProperties} 绑定配置前缀或字段。
     */
    CONFIGURATION_PROPERTIES,
    /**
     * 通过 {@code Environment#getProperty} 等 API 动态读取配置。
     */
    ENVIRONMENT_GET_PROPERTY,
    /**
     * 通过 {@code @ConditionalOnProperty} 控制 Bean 是否创建。
     */
    CONDITIONAL_ON_PROPERTY
}
