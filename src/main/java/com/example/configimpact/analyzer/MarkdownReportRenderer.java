package com.example.configimpact.analyzer;

import com.example.configimpact.model.AnalyzedConfigImpact;
import com.example.configimpact.model.DirectUsage;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MarkdownReportRenderer {

    /**
     * 将结构化影响结果渲染成 Markdown 报告。
     *
     * <p>报告包含两部分：第一部分是配置变更摘要表，便于快速浏览；
     * 第二部分是每个配置项的影响明细、直接引用证据和验证建议。</p>
     *
     * @param impacts 配置项影响分析结果列表
     * @return 可直接写入文件、PR 评论或页面展示的 Markdown 文本
     */
    public String render(List<AnalyzedConfigImpact> impacts) {
        StringBuilder markdown = new StringBuilder();
        markdown.append("# 配置变更影响分析报告\n\n");
        markdown.append("## 变更摘要\n\n");
        markdown.append("| 配置项 | 类型 | 旧值 | 新值 | 风险 |\n");
        markdown.append("|---|---|---|---|---|\n");
        for (AnalyzedConfigImpact impact : impacts) {
            markdown.append("| ")
                    .append(impact.change().key()).append(" | ")
                    .append(impact.change().changeType()).append(" | ")
                    .append(value(impact.change().oldValue())).append(" | ")
                    .append(value(impact.change().newValue())).append(" | ")
                    .append(impact.riskLevel()).append(" |\n");
        }
        markdown.append("\n## 影响明细\n\n");
        for (AnalyzedConfigImpact impact : impacts) {
            markdown.append("### ").append(impact.change().key()).append("\n\n");
            markdown.append("- 风险等级：").append(impact.riskLevel()).append("\n");
            markdown.append("- 变更类型：").append(impact.change().changeType()).append("\n");
            markdown.append("- 旧值：").append(value(impact.change().oldValue())).append("\n");
            markdown.append("- 新值：").append(value(impact.change().newValue())).append("\n\n");
            markdown.append("直接影响代码：\n\n");
            if (impact.directUsages().isEmpty()) {
                markdown.append("- 未找到源码直接引用\n");
            } else {
                for (DirectUsage usage : impact.directUsages()) {
                    markdown.append("- `").append(usage.usageType()).append("` ")
                            .append(usage.className()).append(".").append(usage.memberName())
                            .append(" at `").append(usage.file()).append(":").append(usage.line()).append("`")
                            .append("，证据：`").append(escape(usage.evidence())).append("`\n");
                }
            }
            markdown.append("\n建议验证：\n\n");
            for (String suggestion : impact.suggestions()) {
                markdown.append("- ").append(suggestion).append("\n");
            }
            markdown.append("\n");
        }
        return markdown.toString();
    }

    /**
     * 将配置值格式化为 Markdown 行内代码。
     *
     * <p>{@code null} 会被显示为 {@code <null>}，用于表达新增或删除配置时
     * 某一侧不存在值。非空值会先做 Markdown 表格安全转义。</p>
     *
     * @param value 原始配置值，允许为 {@code null}
     * @return Markdown 安全的行内代码文本
     */
    private String value(String value) {
        return value == null ? "`<null>`" : "`" + escape(value) + "`";
    }

    /**
     * 转义 Markdown 表格和行内展示中容易破坏格式的字符。
     *
     * @param value 原始文本
     * @return 替换竖线和换行后的安全文本
     */
    private String escape(String value) {
        return value.replace("|", "\\|").replace("\n", " ");
    }
}
