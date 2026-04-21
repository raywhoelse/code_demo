package com.example.configimpact.codeimpact.model;

import java.util.List;

/**
 * 一次代码变更影响分析的完整报告。
 *
 * @param baseRef 对比基线
 * @param headRef 对比目标
 * @param changedFiles 本次 Git diff 涉及的文件
 * @param changedSymbols 从 diff 中提取出的变更符号
 * @param candidates 定向搜索召回的候选影响点
 * @param impacts 经过规则或 AI 判断后的最终影响项
 * @param markdown 面向 MR 评论或人工阅读的 Markdown 报告
 */
public record CodeImpactReport(
        String baseRef,
        String headRef,
        List<ChangedFile> changedFiles,
        List<ChangedSymbol> changedSymbols,
        List<ImpactCandidate> candidates,
        List<ImpactItem> impacts,
        String markdown
) {
}
