package com.example.configimpact.model;

/**
 * 配置变更风险等级。
 */
public enum RiskLevel {
    /**
     * 高风险，通常需要启动验证、接口回归或灰度验证。
     */
    HIGH,
    /**
     * 中风险，通常需要验证超时、重试、缓存、外部地址等行为。
     */
    MEDIUM,
    /**
     * 低风险，通常只需要基础冒烟验证。
     */
    LOW
}
