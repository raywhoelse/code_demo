package com.example.configimpact.codeimpact.model;

/**
 * 通过定向搜索召回的候选影响点。
 *
 * @param filePath 命中文件的仓库相对路径
 * @param line 命中行号
 * @param matchedText 命中的源码或配置文本
 * @param keyword 命中的搜索关键词
 * @param reason 查询生成原因，用于解释候选为何被召回
 * @param snippet 命中行附近的轻量上下文；只读取候选文件，不读取全仓库
 */
public record ImpactCandidate(
        String filePath,
        int line,
        String matchedText,
        String keyword,
        String reason,
        String snippet
) {
}
