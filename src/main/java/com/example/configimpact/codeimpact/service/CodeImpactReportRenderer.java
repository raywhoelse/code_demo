package com.example.configimpact.codeimpact.service;

import com.example.configimpact.codeimpact.model.ChangedSymbol;
import com.example.configimpact.codeimpact.model.CodeImpactReport;
import com.example.configimpact.codeimpact.model.ImpactItem;
import org.springframework.stereotype.Component;

/**
 * 将结构化代码影响分析结果渲染为 Markdown。
 *
 * <p>Markdown 文本适合直接写入 MR 评论、飞书/Slack 通知或 DevOps 平台页面。</p>
 */
@Component
public class CodeImpactReportRenderer {

    /**
     * 渲染完整报告。
     *
     * @param report 结构化报告
     * @return Markdown 报告
     */
    public String render(CodeImpactReport report) {
        StringBuilder builder = new StringBuilder();
        builder.append("# AI Code Impact Report\n\n");
        builder.append("- Base: `").append(report.baseRef()).append("`\n");
        builder.append("- Head: `").append(report.headRef()).append("`\n");
        builder.append("- Changed files: ").append(report.changedFiles().size()).append('\n');
        builder.append("- Changed symbols: ").append(report.changedSymbols().size()).append('\n');
        builder.append("- Candidates: ").append(report.candidates().size()).append('\n');
        builder.append("- Final impacts: ").append(report.impacts().size()).append("\n\n");

        builder.append("## Changed Symbols\n\n");
        if (report.changedSymbols().isEmpty()) {
            builder.append("No changed symbols were extracted.\n\n");
        } else {
            for (ChangedSymbol symbol : report.changedSymbols()) {
                builder.append("- `").append(symbol.type()).append("` ")
                        .append(symbol.name())
                        .append(" in `").append(symbol.filePath()).append("`\n");
            }
            builder.append('\n');
        }

        builder.append("## Impact Items\n\n");
        if (report.impacts().isEmpty()) {
            builder.append("No candidate impact items were found by targeted search.\n");
        } else {
            for (ImpactItem impact : report.impacts()) {
                builder.append("### ").append(impact.riskLevel()).append(" - `").append(impact.filePath()).append("`\n\n");
                builder.append("- Relation: `").append(impact.relationType()).append("`\n");
                builder.append("- Reason: ").append(impact.reason()).append('\n');
                builder.append("- Suggested actions:\n");
                impact.suggestedActions().forEach(action -> builder.append("  - ").append(action).append('\n'));
                builder.append('\n');
            }
        }
        return builder.toString();
    }
}
