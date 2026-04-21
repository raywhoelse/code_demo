package com.example.configimpact.codeimpact.api;

/**
 * 代码变更影响分析接口的请求体。
 *
 * @param repoPath Git 仓库本地路径；服务只会在这个仓库内读取 diff 和候选文件
 * @param baseRef 对比基线，例如 {@code origin/main}、{@code main} 或某个提交 SHA
 * @param headRef 对比目标，例如 {@code HEAD} 或某个提交 SHA
 * @param useAi 是否启用 Spring AI 做候选影响判断；为 {@code false} 时只返回规则分析结果
 */
public record CodeImpactAnalyzeRequest(
        String repoPath,
        String baseRef,
        String headRef,
        boolean useAi
) {
}
