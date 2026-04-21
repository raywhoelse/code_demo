package com.example.configimpact.analyzer;

import com.example.configimpact.model.DirectUsage;
import com.example.configimpact.model.UsageType;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JavaUsageScannerTest {

    private final JavaUsageScanner scanner = new JavaUsageScanner();

    /**
     * 验证 Java 源码配置引用扫描能力。
     *
     * <p>测试会扫描当前项目的 {@code src/main/java}，并确认四类核心引用
     * 都能被识别：{@code @Value}、{@code @ConditionalOnProperty}、
     * {@code Environment#getProperty} 和 {@code @ConfigurationProperties}。</p>
     */
    @Test
    void scansSpringConfigurationUsages() {
        List<DirectUsage> usages = scanner.scan(Path.of("src/main/java"));

        assertThat(usages).anyMatch(usage ->
                usage.usageType() == UsageType.VALUE_ANNOTATION
                        && usage.configKey().equals("payment.retry-count"));
        assertThat(usages).anyMatch(usage ->
                usage.usageType() == UsageType.CONDITIONAL_ON_PROPERTY
                        && usage.configKey().equals("payment.enabled"));
        assertThat(usages).anyMatch(usage ->
                usage.usageType() == UsageType.ENVIRONMENT_GET_PROPERTY
                        && usage.configKey().equals("payment.region"));
        assertThat(usages).anyMatch(usage ->
                usage.usageType() == UsageType.CONFIGURATION_PROPERTIES
                        && usage.configKey().equals("payment.timeout-millis"));
    }
}
