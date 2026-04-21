package com.example.configimpact.codeimpact.model;

import java.util.List;

/**
 * 围绕变更符号生成的一条定向搜索查询。
 *
 * @param keyword 要传给 {@code git grep --fixed-strings} 的关键词
 * @param includePaths 限定搜索路径，避免在仓库内做无边界的全文扫描
 * @param reason 生成该查询的原因，便于报告解释和排查误报
 */
public record SearchQuery(
        String keyword,
        List<String> includePaths,
        String reason
) {
}
