package com.example.configimpact.codeimpact.service;

import com.example.configimpact.codeimpact.model.ChangedSymbol;
import com.example.configimpact.codeimpact.model.SearchQuery;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 将变更符号转换成有限数量的 {@code git grep} 定向查询。
 *
 * <p>这是“不建图、不全量扫描”的关键：AI 或规则先把 diff 变成符号，
 * 然后本组件只围绕这些符号生成关键词，而不是对仓库做全量语义索引。</p>
 */
@Component
public class SearchQueryPlanner {

    private static final List<String> DEFAULT_INCLUDE_PATHS = List.of(
            "src/main/java",
            "src/test/java",
            "src/main/resources",
            "config",
            "deploy",
            "k8s",
            "helm",
            "charts",
            ".github",
            ".gitlab-ci.yml",
            "Dockerfile",
            "docker-compose.yml"
    );

    /**
     * 为所有变更符号生成去重后的搜索查询。
     *
     * @param symbols 从 diff 中抽取出的变更符号
     * @return 可执行的定向搜索查询
     */
    public List<SearchQuery> plan(List<ChangedSymbol> symbols) {
        Set<String> seen = new LinkedHashSet<>();
        List<SearchQuery> queries = new ArrayList<>();
        for (ChangedSymbol symbol : symbols) {
            for (String keyword : keywordsFor(symbol)) {
                String normalized = keyword.trim();
                if (normalized.length() < 3) {
                    continue;
                }
                String key = normalized + "|" + symbol.type();
                if (seen.add(key)) {
                    queries.add(new SearchQuery(normalized, DEFAULT_INCLUDE_PATHS, reasonFor(symbol)));
                }
            }
        }
        return queries;
    }

    /**
     * 根据符号类型生成搜索关键词。
     *
     * @param symbol 单个变更符号
     * @return 搜索关键词列表
     */
    private List<String> keywordsFor(ChangedSymbol symbol) {
        return switch (symbol.type()) {
            case "CLASS" -> List.of(symbol.name(), "new " + symbol.name(), "extends " + symbol.name(), "implements " + symbol.name());
            case "METHOD" -> methodKeywords(symbol);
            case "CONSTANT" -> List.of(symbol.name(), "." + symbol.name(), symbol.owner().isBlank() ? symbol.name() : symbol.owner() + "." + symbol.name());
            case "CONFIG_KEY" -> configKeyKeywords(symbol.name());
            case "API_PATH" -> apiPathKeywords(symbol.name());
            default -> List.of(symbol.name());
        };
    }

    /**
     * 为方法变更生成调用点搜索关键词。
     *
     * @param symbol 方法符号
     * @return 方法相关搜索词
     */
    private List<String> methodKeywords(ChangedSymbol symbol) {
        List<String> keywords = new ArrayList<>();
        keywords.add(symbol.name() + "(");
        keywords.add("." + symbol.name() + "(");
        keywords.add("::" + symbol.name());
        if (!symbol.owner().isBlank()) {
            keywords.add(symbol.owner() + "." + symbol.name() + "(");
        }
        return keywords;
    }

    /**
     * 为 Spring Boot 配置 key 生成 relaxed binding 常见变体。
     *
     * @param key 原始配置 key
     * @return 配置 key 的常见写法
     */
    private List<String> configKeyKeywords(String key) {
        String camel = toCamelCase(key);
        String upperSnake = key.replace('.', '_').replace('-', '_').toUpperCase(Locale.ROOT);
        String lastSegment = key.contains(".") ? key.substring(key.lastIndexOf('.') + 1) : key;
        String prefix = key.contains(".") ? key.substring(0, key.indexOf('.')) : key;
        return List.of(key, camel, upperSnake, lastSegment, toCamelCase(lastSegment), prefix, "ConfigurationProperties");
    }

    /**
     * 为 API path 生成路径级搜索词。
     *
     * @param path API 路径
     * @return API 搜索词
     */
    private List<String> apiPathKeywords(String path) {
        List<String> keywords = new ArrayList<>();
        keywords.add(path);
        for (String part : path.split("/")) {
            if (!part.isBlank() && !part.startsWith("{")) {
                keywords.add("/" + part);
            }
        }
        return keywords;
    }

    /**
     * 将 kebab/snake/dot 配置名转换成 camelCase 近似写法。
     *
     * @param value 原始 key 或 key 片段
     * @return camelCase 近似结果
     */
    private String toCamelCase(String value) {
        StringBuilder builder = new StringBuilder();
        boolean upperNext = false;
        for (char ch : value.toCharArray()) {
            if (ch == '-' || ch == '_' || ch == '.') {
                upperNext = true;
                continue;
            }
            builder.append(upperNext ? Character.toUpperCase(ch) : ch);
            upperNext = false;
        }
        return builder.toString();
    }

    /**
     * 生成人类可读的查询原因。
     *
     * @param symbol 变更符号
     * @return 查询原因说明
     */
    private String reasonFor(ChangedSymbol symbol) {
        return "Search references for changed " + symbol.type() + " " + symbol.name() + " from " + symbol.filePath();
    }
}
