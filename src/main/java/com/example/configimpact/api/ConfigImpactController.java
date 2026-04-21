package com.example.configimpact.api;

import com.example.configimpact.analyzer.ImpactAnalysisService;
import com.example.configimpact.model.ImpactReport;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Path;

@RestController
@RequestMapping("/api/config-impact")
public class ConfigImpactController {

    private final ImpactAnalysisService impactAnalysisService;

    /**
     * 创建配置影响分析接口控制器。
     *
     * @param impactAnalysisService 配置影响分析服务，负责执行实际分析逻辑
     */
    public ConfigImpactController(ImpactAnalysisService impactAnalysisService) {
        this.impactAnalysisService = impactAnalysisService;
    }

    /**
     * 分析调用方指定的配置文件和源码目录。
     *
     * <p>这是正式分析入口，调用方可以传入任意旧配置文件、新配置文件和源码根目录。
     * 返回值同时包含结构化 JSON 和 Markdown 报告，方便接入平台、CI 或 PR 评论。</p>
     *
     * @param request 分析请求体
     * @return 配置变更影响分析报告
     */
    @PostMapping("/analyze")
    public ImpactReport analyze(@RequestBody AnalyzeRequest request) {
        return impactAnalysisService.analyze(
                Path.of(request.oldConfigFile()),
                Path.of(request.newConfigFile()),
                Path.of(request.sourceRoot())
        );
    }

    /**
     * 使用项目内置样例执行一次配置影响分析。
     *
     * <p>该接口方便本地演示，不需要调用方准备配置文件。它会比较
     * {@code sample/application-old.yml} 和 {@code sample/application-new.yml}，
     * 并扫描当前项目的 {@code src/main/java}。</p>
     *
     * @return 内置样例的配置变更影响分析报告
     * @throws IOException classpath 样例文件无法读取时抛出
     */
    @GetMapping("/sample")
    public ImpactReport sample() throws IOException {
        Path oldConfig = new ClassPathResource("sample/application-old.yml").getFile().toPath();
        Path newConfig = new ClassPathResource("sample/application-new.yml").getFile().toPath();
        Path sourceRoot = Path.of(System.getProperty("user.dir"), "src/main/java");
        return impactAnalysisService.analyze(oldConfig, newConfig, sourceRoot);
    }
}
