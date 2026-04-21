package com.example.configimpact.codeimpact.service;

import com.example.configimpact.codeimpact.model.ChangedFile;
import com.example.configimpact.codeimpact.model.ImpactCandidate;
import com.example.configimpact.codeimpact.model.SearchQuery;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 使用 {@code git grep} 执行按关键词的仓库内定向搜索。
 *
 * <p>该组件不解析全仓库 AST，也不建立索引。它只执行由 {@link SearchQueryPlanner}
 * 生成的有限关键词查询，并且跳过本次变更文件自身，尽量把结果限制为“谁引用了本次变更”。</p>
 */
@Component
public class TargetedRepoSearcher {

    private static final int MAX_CANDIDATES_PER_QUERY = 30;
    private static final Duration COMMAND_TIMEOUT = Duration.ofSeconds(8);

    /**
     * 执行所有定向查询并返回去重后的候选影响点。
     *
     * @param repoPath 仓库本地路径
     * @param queries 定向查询列表
     * @param changedFiles 本次变更文件；用于跳过自身命中
     * @return 候选影响点列表
     */
    public List<ImpactCandidate> search(Path repoPath, List<SearchQuery> queries, List<ChangedFile> changedFiles) {
        Set<String> changedPaths = changedPaths(changedFiles);
        Map<String, ImpactCandidate> candidates = new LinkedHashMap<>();
        for (SearchQuery query : queries) {
            for (ImpactCandidate candidate : searchOne(repoPath, query, changedPaths)) {
                String key = candidate.filePath() + ":" + candidate.line() + ":" + candidate.keyword();
                candidates.putIfAbsent(key, candidate);
            }
        }
        return new ArrayList<>(candidates.values());
    }

    /**
     * 执行单条 {@code git grep} 查询。
     *
     * @param repoPath 仓库本地路径
     * @param query 单条搜索查询
     * @param changedPaths 本次变更文件路径集合
     * @return 当前查询命中的候选影响点
     */
    private List<ImpactCandidate> searchOne(Path repoPath, SearchQuery query, Set<String> changedPaths) {
        List<String> includePaths = existingIncludePaths(repoPath, query.includePaths());
        if (includePaths.isEmpty()) {
            includePaths = List.of(".");
        }
        List<String> command = new ArrayList<>();
        command.add("git");
        command.add("-C");
        command.add(repoPath.toString());
        command.add("grep");
        command.add("-n");
        command.add("--fixed-strings");
        command.add("--");
        command.add(query.keyword());
        command.addAll(includePaths);

        List<ImpactCandidate> candidates = new ArrayList<>();
        try {
            Process process = new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .start();
            boolean finished = process.waitFor(COMMAND_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                return candidates;
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null && candidates.size() < MAX_CANDIDATES_PER_QUERY) {
                    parseGrepLine(repoPath, query, changedPaths, line).ifPresent(candidates::add);
                }
            }
        } catch (Exception ignored) {
            return List.of();
        }
        return candidates;
    }

    /**
     * 过滤不存在的 pathspec，避免 {@code git grep} 因某个目录缺失导致整条查询失败。
     *
     * <p>不同仓库的部署目录命名差异很大，例如有的仓库没有 {@code helm} 或
     * {@code k8s} 目录。这里先在工作区中检查路径是否存在，只把真实存在的路径
     * 传给 {@code git grep}，让一个缺失目录不会影响其他有效路径的召回。</p>
     *
     * @param repoPath 仓库本地路径
     * @param includePaths 原始搜索路径列表
     * @return 当前仓库中实际存在的搜索路径列表
     */
    private List<String> existingIncludePaths(Path repoPath, List<String> includePaths) {
        return includePaths.stream()
                .filter(path -> Files.exists(repoPath.resolve(path)))
                .toList();
    }

    /**
     * 解析 {@code git grep -n} 输出的一行。
     *
     * @param repoPath 仓库本地路径
     * @param query 当前查询
     * @param changedPaths 本次变更文件集合
     * @param line grep 输出行
     * @return 可选候选影响点
     */
    private java.util.Optional<ImpactCandidate> parseGrepLine(Path repoPath, SearchQuery query, Set<String> changedPaths, String line) {
        String[] parts = line.split(":", 3);
        if (parts.length < 3) {
            return java.util.Optional.empty();
        }
        String filePath = parts[0];
        if (changedPaths.contains(filePath)) {
            return java.util.Optional.empty();
        }
        int lineNumber;
        try {
            lineNumber = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return java.util.Optional.empty();
        }
        String snippet = readSnippet(repoPath.resolve(filePath), lineNumber);
        return java.util.Optional.of(new ImpactCandidate(
                filePath,
                lineNumber,
                parts[2].trim(),
                query.keyword(),
                query.reason(),
                snippet
        ));
    }

    /**
     * 读取命中行附近少量上下文，供 AI 判断关系真实性。
     *
     * @param file 文件绝对路径
     * @param lineNumber 命中行号
     * @return 命中行前后几行文本
     */
    private String readSnippet(Path file, int lineNumber) {
        try {
            List<String> lines = Files.readAllLines(file);
            int from = Math.max(0, lineNumber - 4);
            int to = Math.min(lines.size(), lineNumber + 3);
            StringBuilder builder = new StringBuilder();
            for (int i = from; i < to; i++) {
                builder.append(i + 1).append(": ").append(lines.get(i)).append('\n');
            }
            return builder.toString();
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * 提取本次变更文件路径集合。
     *
     * @param changedFiles 本次变更文件
     * @return 仓库相对路径集合
     */
    private Set<String> changedPaths(List<ChangedFile> changedFiles) {
        Set<String> paths = new HashSet<>();
        changedFiles.forEach(file -> paths.add(file.path()));
        return paths;
    }
}
