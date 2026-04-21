package com.example.configimpact.analyzer;

import com.example.configimpact.model.AnalyzedConfigImpact;
import com.example.configimpact.model.ConfigChange;
import com.example.configimpact.model.DirectUsage;
import com.example.configimpact.model.ImpactReport;
import com.example.configimpact.model.RiskLevel;
import com.example.configimpact.model.UsageType;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.List;

@Service
public class ImpactAnalysisService {

    private final ConfigDiffAnalyzer configDiffAnalyzer;
    private final JavaUsageScanner javaUsageScanner;
    private final RiskEngine riskEngine;
    private final MarkdownReportRenderer markdownReportRenderer;

    /**
     * 创建配置影响分析服务。
     *
     * <p>该服务负责串联完整流程：配置差异分析、源码引用扫描、
     * 变更项和引用点匹配、风险分级、报告渲染。</p>
     *
     * @param configDiffAnalyzer 配置文件差异分析器
     * @param javaUsageScanner Java 源码配置引用扫描器
     * @param riskEngine 风险分级与验证建议生成器
     * @param markdownReportRenderer Markdown 报告渲染器
     */
    public ImpactAnalysisService(ConfigDiffAnalyzer configDiffAnalyzer,
                                 JavaUsageScanner javaUsageScanner,
                                 RiskEngine riskEngine,
                                 MarkdownReportRenderer markdownReportRenderer) {
        this.configDiffAnalyzer = configDiffAnalyzer;
        this.javaUsageScanner = javaUsageScanner;
        this.riskEngine = riskEngine;
        this.markdownReportRenderer = markdownReportRenderer;
    }

    /**
     * 执行一次完整的配置变更影响分析。
     *
     * <p>输入旧配置文件、新配置文件和源码根目录，输出结构化影响结果和
     * Markdown 文本报告。这个方法是 Controller 和未来 CLI 最适合复用的入口。</p>
     *
     * @param oldConfigFile 旧版本配置文件路径
     * @param newConfigFile 新版本配置文件路径
     * @param sourceRoot Java 源码根目录，一般是 {@code src/main/java}
     * @return 包含结构化影响列表和 Markdown 报告的分析结果
     */
    public ImpactReport analyze(Path oldConfigFile, Path newConfigFile, Path sourceRoot) {
        List<ConfigChange> changes = configDiffAnalyzer.compare(oldConfigFile, newConfigFile);
        List<DirectUsage> allUsages = javaUsageScanner.scan(sourceRoot);
        List<AnalyzedConfigImpact> impacts = changes.stream()
                .map(change -> analyzeOne(change, allUsages))
                .toList();
        return new ImpactReport(impacts, markdownReportRenderer.render(impacts));
    }

    /**
     * 分析单个配置项变更的影响。
     *
     * <p>该方法会从所有源码引用点中筛选出与当前配置 key 匹配的引用，
     * 然后根据变更类型、配置名称和引用类型计算风险等级，最后生成验证建议。</p>
     *
     * @param change 单个配置项变更
     * @param allUsages 当前源码根目录下扫描到的所有配置引用
     * @return 单个配置项的影响分析结果
     */
    private AnalyzedConfigImpact analyzeOne(ConfigChange change, List<DirectUsage> allUsages) {
        List<DirectUsage> matchedUsages = allUsages.stream()
                .filter(usage -> matches(change.key(), usage))
                .toList();
        RiskLevel riskLevel = riskEngine.evaluate(change, matchedUsages);
        return new AnalyzedConfigImpact(
                change,
                riskLevel,
                matchedUsages,
                riskEngine.suggestions(change, matchedUsages, riskLevel)
        );
    }

    /**
     * 判断配置变更 key 是否命中某个源码引用点。
     *
     * <p>普通引用要求 relaxed binding 后完全相等；
     * {@code @ConfigurationProperties} 的前缀引用比较特殊，只要变更 key
     * 落在配置类前缀之下，也应该视为命中。</p>
     *
     * @param changedKey 发生变更的配置 key
     * @param usage 源码中的配置引用点
     * @return 如果该引用点受当前配置变更影响，返回 {@code true}
     */
    private boolean matches(String changedKey, DirectUsage usage) {
        if (usage.usageType() == UsageType.CONFIGURATION_PROPERTIES) {
            return ConfigKeyUtils.relaxedEquals(changedKey, usage.configKey())
                    || ConfigKeyUtils.relaxedStartsWith(changedKey, usage.configKey());
        }
        return ConfigKeyUtils.relaxedEquals(changedKey, usage.configKey());
    }
}
