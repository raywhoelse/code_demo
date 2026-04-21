package com.example.configimpact.analyzer;

import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

@Component
public class ConfigFileParser {

    /**
     * 根据文件扩展名解析配置文件。
     *
     * <p>当前 demo 支持 {@code .yml}、{@code .yaml} 和 {@code .properties}。
     * 解析结果会统一变成扁平化 key-value，例如 YAML 中的
     * {@code payment.client.base-url} 会作为一个完整 key 输出。</p>
     *
     * @param file 待解析的配置文件路径
     * @return 扁平化后的配置 key-value 映射
     */
    public Map<String, String> parse(Path file) {
        String name = file.getFileName().toString();
        try {
            if (name.endsWith(".yml") || name.endsWith(".yaml")) {
                return parseYaml(file);
            }
            if (name.endsWith(".properties")) {
                return parseProperties(file);
            }
            throw new IllegalArgumentException("Unsupported config file type: " + file);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to parse config file: " + file, e);
        }
    }

    /**
     * 解析 YAML 配置文件，并支持 YAML 多文档格式。
     *
     * <p>Spring Boot 的配置文件可能包含多个 {@code ---} 文档块。
     * 这里会逐个读取文档并展开到同一个结果 Map 中；如果多个文档出现相同 key，
     * 后读取的值会覆盖先读取的值。生产级实现还应结合 profile 激活条件进一步判断。</p>
     *
     * @param file YAML 文件路径
     * @return 扁平化后的配置 key-value 映射
     * @throws IOException 文件读取失败时抛出
     */
    private Map<String, String> parseYaml(Path file) throws IOException {
        Map<String, String> result = new LinkedHashMap<>();
        Yaml yaml = new Yaml();
        try (InputStream inputStream = Files.newInputStream(file)) {
            for (Object document : yaml.loadAll(inputStream)) {
                flattenYaml("", document, result);
            }
        }
        return result;
    }

    /**
     * 递归展开 YAML 节点。
     *
     * <p>Map 节点会通过点号拼接成层级 key，List 节点会使用
     * {@code [index]} 标记数组位置，普通标量值会写入最终结果。</p>
     *
     * @param prefix 当前递归路径上的配置前缀
     * @param value 当前 YAML 节点值，可能是 Map、List 或普通标量
     * @param result 扁平化结果容器
     */
    private void flattenYaml(String prefix, Object value, Map<String, String> result) {
        if (value instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key = String.valueOf(entry.getKey());
                String fullKey = prefix.isBlank() ? key : prefix + "." + key;
                flattenYaml(fullKey, entry.getValue(), result);
            }
            return;
        }
        if (value instanceof List<?> list) {
            for (int i = 0; i < list.size(); i++) {
                flattenYaml(prefix + "[" + i + "]", list.get(i), result);
            }
            return;
        }
        if (!prefix.isBlank()) {
            result.put(prefix, value == null ? "" : String.valueOf(value));
        }
    }

    /**
     * 解析 Java properties 配置文件。
     *
     * <p>{@link Properties} 会直接读取 {@code key=value} 形式的内容。
     * 这里保留原始 key，不额外做 relaxed binding 规整；规整匹配放在后续影响分析阶段完成。</p>
     *
     * @param file properties 文件路径
     * @return 配置 key-value 映射
     * @throws IOException 文件读取失败时抛出
     */
    private Map<String, String> parseProperties(Path file) throws IOException {
        Properties properties = new Properties();
        try (InputStream inputStream = Files.newInputStream(file)) {
            properties.load(inputStream);
        }
        Map<String, String> result = new LinkedHashMap<>();
        for (String name : properties.stringPropertyNames()) {
            result.put(name, properties.getProperty(name));
        }
        return result;
    }
}
