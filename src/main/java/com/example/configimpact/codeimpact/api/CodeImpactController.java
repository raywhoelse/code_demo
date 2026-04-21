package com.example.configimpact.codeimpact.api;

import com.example.configimpact.codeimpact.model.CodeImpactReport;
import com.example.configimpact.codeimpact.service.CodeImpactAnalysisService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Path;

/**
 * 面向 Git 提交或 MR 的代码变更影响分析接口。
 *
 * <p>这个控制器和原有 {@code /api/config-impact} 不冲突。原接口专注配置文件变更；
 * 这里专注任意 Java 公共类、方法、常量、配置 key、接口路径等变更的影响范围分析。</p>
 */
@RestController
@RequestMapping("/api/code-impact")
public class CodeImpactController {

    private final CodeImpactAnalysisService codeImpactAnalysisService;

    /**
     * 创建代码影响分析控制器。
     *
     * @param codeImpactAnalysisService 代码影响分析应用服务，负责串联完整分析流程
     */
    public CodeImpactController(CodeImpactAnalysisService codeImpactAnalysisService) {
        this.codeImpactAnalysisService = codeImpactAnalysisService;
    }

    /**
     * 基于 Git diff 执行一次按需影响分析。
     *
     * <p>该接口不会构建知识图谱，也不会全量 AST 扫描项目。它只读取本次 diff、
     * diff 中涉及的变更文件，以及 {@code git grep} 命中的候选文件片段。</p>
     *
     * @param request 分析请求，包含仓库路径、base/head 和是否启用 AI
     * @return 结构化影响报告和 Markdown 报告文本
     */
    @PostMapping("/analyze")
    public CodeImpactReport analyze(@RequestBody CodeImpactAnalyzeRequest request) {
        return codeImpactAnalysisService.analyze(
                Path.of(request.repoPath()),
                request.baseRef(),
                request.headRef(),
                request.useAi()
        );
    }
}
