package com.example.configimpact.model;

import java.util.List;

/**
 * 一次配置影响分析的完整报告。
 *
 * @param impacts 结构化影响结果，便于平台或前端进一步处理
 * @param markdown 人类可读的 Markdown 报告文本
 */
public record ImpactReport(
        List<AnalyzedConfigImpact> impacts,
        String markdown
) {
}
