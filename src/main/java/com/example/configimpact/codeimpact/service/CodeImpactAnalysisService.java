package com.example.configimpact.codeimpact.service;

import com.example.configimpact.codeimpact.model.ChangedFile;
import com.example.configimpact.codeimpact.model.ChangedSymbol;
import com.example.configimpact.codeimpact.model.CodeImpactReport;
import com.example.configimpact.codeimpact.model.ImpactCandidate;
import com.example.configimpact.codeimpact.model.ImpactItem;
import com.example.configimpact.codeimpact.model.SearchQuery;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.List;

/**
 * 代码变更影响分析的应用服务。
 *
 * <p>完整流程是：读取 Git diff、从 diff 提取变更符号、生成定向搜索词、
 * 执行 {@code git grep} 找候选引用、用 Spring AI 或规则判断最终影响。
 * 该流程不构建知识图谱，也不对项目做每次全量扫描。</p>
 */
@Service
public class CodeImpactAnalysisService {

    private final GitDiffService gitDiffService;
    private final ChangedSymbolExtractor changedSymbolExtractor;
    private final SearchQueryPlanner searchQueryPlanner;
    private final TargetedRepoSearcher targetedRepoSearcher;
    private final AiImpactReasoner aiImpactReasoner;
    private final CodeImpactReportRenderer reportRenderer;

    /**
     * 创建代码影响分析服务。
     *
     * @param gitDiffService Git diff 读取服务
     * @param changedSymbolExtractor 变更符号提取器
     * @param searchQueryPlanner 定向搜索词生成器
     * @param targetedRepoSearcher 定向搜索执行器
     * @param aiImpactReasoner AI 或规则影响判断器
     * @param reportRenderer Markdown 报告渲染器
     */
    public CodeImpactAnalysisService(GitDiffService gitDiffService,
                                     ChangedSymbolExtractor changedSymbolExtractor,
                                     SearchQueryPlanner searchQueryPlanner,
                                     TargetedRepoSearcher targetedRepoSearcher,
                                     AiImpactReasoner aiImpactReasoner,
                                     CodeImpactReportRenderer reportRenderer) {
        this.gitDiffService = gitDiffService;
        this.changedSymbolExtractor = changedSymbolExtractor;
        this.searchQueryPlanner = searchQueryPlanner;
        this.targetedRepoSearcher = targetedRepoSearcher;
        this.aiImpactReasoner = aiImpactReasoner;
        this.reportRenderer = reportRenderer;
    }

    /**
     * 执行一次完整的代码变更影响分析。
     *
     * @param repoPath 仓库本地路径
     * @param baseRef 对比基线
     * @param headRef 对比目标
     * @param useAi 是否启用 Spring AI 判断
     * @return 完整代码影响分析报告
     */
    public CodeImpactReport analyze(Path repoPath, String baseRef, String headRef, boolean useAi) {
        List<ChangedFile> changedFiles = gitDiffService.diff(repoPath, baseRef, headRef);
        List<ChangedSymbol> changedSymbols = changedSymbolExtractor.extract(changedFiles);
        List<SearchQuery> queries = searchQueryPlanner.plan(changedSymbols);
        List<ImpactCandidate> candidates = targetedRepoSearcher.search(repoPath, queries, changedFiles);
        List<ImpactItem> impacts = aiImpactReasoner.reason(changedSymbols, candidates, useAi);

        CodeImpactReport reportWithoutMarkdown = new CodeImpactReport(
                baseRef,
                headRef,
                changedFiles,
                changedSymbols,
                candidates,
                impacts,
                ""
        );
        return new CodeImpactReport(
                baseRef,
                headRef,
                changedFiles,
                changedSymbols,
                candidates,
                impacts,
                reportRenderer.render(reportWithoutMarkdown)
        );
    }
}
