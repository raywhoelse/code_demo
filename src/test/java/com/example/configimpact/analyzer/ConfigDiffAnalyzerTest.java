package com.example.configimpact.analyzer;

import com.example.configimpact.model.ConfigChange;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ConfigDiffAnalyzerTest {

    private final ConfigDiffAnalyzer analyzer = new ConfigDiffAnalyzer(new ConfigFileParser());

    /**
     * 验证 YAML 配置文件比较能力。
     *
     * <p>测试使用内置 old/new 样例配置，确认分析器能够识别普通字段、
     * kebab-case 字段和嵌套字段的变更。</p>
     */
    @Test
    void comparesYamlFiles() {
        Path oldFile = Path.of("src/main/resources/sample/application-old.yml");
        Path newFile = Path.of("src/main/resources/sample/application-new.yml");

        List<ConfigChange> changes = analyzer.compare(oldFile, newFile);

        assertThat(changes).extracting(ConfigChange::key)
                .contains("payment.enabled", "payment.timeout-millis", "payment.client.base-url");
    }
}
