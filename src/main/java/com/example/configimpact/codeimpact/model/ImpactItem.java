package com.example.configimpact.codeimpact.model;

import java.util.List;

/**
 * AI 或规则判断后的最终影响项。
 *
 * @param filePath 受影响文件
 * @param relationType 关系类型，例如 {@code METHOD_CALLER}、{@code CONSTANT_USER}、{@code TEST}
 * @param riskLevel 风险等级，例如 {@code HIGH}、{@code MEDIUM}、{@code LOW}
 * @param reason 受影响原因，要求可被人工复核
 * @param suggestedActions 建议动作，例如运行哪些测试或检查哪些配置
 */
public record ImpactItem(
        String filePath,
        String relationType,
        String riskLevel,
        String reason,
        List<String> suggestedActions
) {
}
