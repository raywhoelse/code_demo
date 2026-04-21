package com.example.configimpact.model;

import java.util.List;

/**
 * 单个配置项变更的完整影响分析结果。
 *
 * @param change 配置项变更本身，包括 key、旧值、新值和变更类型
 * @param riskLevel 根据规则计算出的风险等级
 * @param directUsages 当前配置项命中的源码直接引用点
 * @param suggestions 面向研发、测试或发布人员的验证建议
 */
public record AnalyzedConfigImpact(
        ConfigChange change,
        RiskLevel riskLevel,
        List<DirectUsage> directUsages,
        List<String> suggestions
) {
}
