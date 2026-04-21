package com.example.configimpact.api;

/**
 * 配置影响分析接口的请求体。
 *
 * @param oldConfigFile 旧版本配置文件的绝对路径或当前工作目录下的相对路径
 * @param newConfigFile 新版本配置文件的绝对路径或当前工作目录下的相对路径
 * @param sourceRoot Java 源码根目录，通常是 {@code src/main/java}
 */
public record AnalyzeRequest(
        String oldConfigFile,
        String newConfigFile,
        String sourceRoot
) {
}
