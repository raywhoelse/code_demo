package com.example.configimpact.codeimpact.service;

import com.example.configimpact.codeimpact.model.ChangedSymbol;
import com.example.configimpact.codeimpact.model.ImpactCandidate;
import com.example.configimpact.codeimpact.model.ImpactItem;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 使用 Spring AI 对定向搜索召回的候选项做二次判断和排序。
 *
 * <p>AI 不直接读取整个仓库，也不自由发挥猜测影响范围。它只接收：
 * 变更符号、候选命中行、候选文件片段，然后判断候选是否真的受影响。
 * 如果没有配置 Gemini API key 或模型调用失败，本组件会自动回退到规则判断。</p>
 */
@Component
public class AiImpactReasoner {

    private static final int MAX_CANDIDATES_FOR_AI = 60;

    private final ObjectProvider<ChatClient.Builder> chatClientBuilderProvider;
    private final ObjectMapper objectMapper;

    /**
     * 创建 AI 影响判断器。
     *
     * @param chatClientBuilderProvider Spring AI 自动配置的 ChatClient builder；未配置模型时可以为空
     * @param objectMapper Jackson 对象映射器，用于解析 AI JSON 输出
     */
    public AiImpactReasoner(ObjectProvider<ChatClient.Builder> chatClientBuilderProvider, ObjectMapper objectMapper) {
        this.chatClientBuilderProvider = chatClientBuilderProvider;
        this.objectMapper = objectMapper;
    }

    /**
     * 对候选影响点进行判断。
     *
     * @param symbols 本次变更符号
     * @param candidates 定向搜索召回的候选影响点
     * @param useAi 是否启用 AI
     * @return 最终影响项
     */
    public List<ImpactItem> reason(List<ChangedSymbol> symbols, List<ImpactCandidate> candidates, boolean useAi) {
        if (!useAi || candidates.isEmpty()) {
            return ruleBasedImpacts(candidates);
        }
        ChatClient.Builder builder = chatClientBuilderProvider.getIfAvailable();
        if (builder == null) {
            return ruleBasedImpacts(candidates);
        }
        try {
            ChatClient chatClient = builder.build();
            List<ImpactItem> impacts = new ArrayList<>();
            for (List<ImpactCandidate> batch : candidateBatches(candidates)) {
                List<ImpactItem> batchImpacts = reasonBatch(chatClient, symbols, batch);
                impacts.addAll(batchImpacts.isEmpty() ? ruleBasedImpacts(batch) : batchImpacts);
            }
            return impacts;
        } catch (Exception e) {
            return ruleBasedImpacts(candidates);
        }
    }

    /**
     * 对单个候选批次调用 AI 判断。
     *
     * <p>如果当前批次模型返回空结果或 JSON 解析失败，调用方会对该批次使用规则兜底。
     * 这样即使候选超过单次 prompt 限制，也不会丢掉后续候选。</p>
     *
     * @param chatClient Spring AI ChatClient
     * @param symbols 本次变更符号
     * @param batch 当前候选批次
     * @return 当前批次的 AI 影响判断结果
     */
    private List<ImpactItem> reasonBatch(ChatClient chatClient, List<ChangedSymbol> symbols, List<ImpactCandidate> batch) {
        String content = chatClient
                .prompt()
                .system(systemPrompt())
                .user(userPrompt(symbols, batch))
                .call()
                .content();
        return parseImpacts(content);
    }

    /**
     * Spring AI 系统提示词，限定模型角色和输出格式。
     *
     * @return 系统提示词
     */
    private String systemPrompt() {
        return """
                你是 DevOps 代码变更影响分析器。
                你只能基于输入的变更符号和候选片段判断影响范围。
                不要假设仓库里存在输入之外的文件。
                只输出 JSON 数组，不要 Markdown，不要解释性前后缀。
                JSON 字段必须是：filePath, relationType, riskLevel, reason, suggestedActions。
                riskLevel 只能是 HIGH, MEDIUM, LOW。
                relationType 可以是 METHOD_CALLER, CLASS_USER, CONSTANT_USER, CONFIG_USER, API_CLIENT, TEST, BUILD_OR_DEPLOY, UNKNOWN。
                """;
    }

    /**
     * 构造用户提示词，包含变更符号和候选片段。
     *
     * @param symbols 变更符号
     * @param candidates 候选影响点
     * @return 用户提示词
     */
    private String userPrompt(List<ChangedSymbol> symbols, List<ImpactCandidate> candidates) {
        try {
            return """
                    请判断下面候选项是否真的受本次变更影响，并按风险从高到低输出 JSON 数组。

                    变更符号：
                    %s

                    候选命中：
                    %s
                    """.formatted(
                    objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(symbols),
                    objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(candidates)
            );
        } catch (Exception e) {
            throw new IllegalStateException("Failed to build AI prompt", e);
        }
    }

    /**
     * 限制传给 AI 的候选数量，避免 prompt 过大导致成本和延迟不可控。
     *
     * @param candidates 原始候选列表
     * @return 限制后的候选列表
     */
    private List<List<ImpactCandidate>> candidateBatches(List<ImpactCandidate> candidates) {
        List<List<ImpactCandidate>> batches = new ArrayList<>();
        for (int start = 0; start < candidates.size(); start += MAX_CANDIDATES_FOR_AI) {
            int end = Math.min(candidates.size(), start + MAX_CANDIDATES_FOR_AI);
            batches.add(candidates.subList(start, end));
        }
        return batches;
    }

    /**
     * 解析 AI 输出的 JSON 数组。
     *
     * @param content AI 返回文本
     * @return 影响项列表；解析失败时返回空列表
     */
    private List<ImpactItem> parseImpacts(String content) {
        if (content == null || content.isBlank()) {
            return List.of();
        }
        try {
            String json = extractJsonArray(content);
            return objectMapper.readValue(json, new TypeReference<List<ImpactItem>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    /**
     * 从模型文本中截取 JSON 数组，兼容偶尔出现的前后缀。
     *
     * @param content 模型原始输出
     * @return JSON 数组文本
     */
    private String extractJsonArray(String content) {
        int start = content.indexOf('[');
        int end = content.lastIndexOf(']');
        if (start >= 0 && end > start) {
            return content.substring(start, end + 1);
        }
        return content;
    }

    /**
     * 无 AI 或 AI 失败时的规则兜底判断。
     *
     * @param candidates 候选影响点
     * @return 规则生成的影响项
     */
    private List<ImpactItem> ruleBasedImpacts(List<ImpactCandidate> candidates) {
        List<ImpactItem> impacts = new ArrayList<>();
        candidates.stream()
                .sorted(Comparator.comparing(ImpactCandidate::filePath).thenComparing(ImpactCandidate::line))
                .forEach(candidate -> impacts.add(new ImpactItem(
                        candidate.filePath(),
                        relationType(candidate),
                        riskLevel(candidate),
                        "Matched keyword '" + candidate.keyword() + "' at line " + candidate.line() + ": " + candidate.matchedText(),
                        suggestedActions(candidate)
                )));
        return impacts;
    }

    /**
     * 根据文件路径和命中文本粗略判断关系类型。
     *
     * @param candidate 候选影响点
     * @return 关系类型
     */
    private String relationType(ImpactCandidate candidate) {
        String path = candidate.filePath().toLowerCase();
        String text = candidate.matchedText();
        if (path.contains("/test/") || path.endsWith("test.java") || path.endsWith("tests.java")) {
            return "TEST";
        }
        if (path.contains("docker") || path.contains("k8s") || path.contains("helm") || path.contains("deploy")) {
            return "BUILD_OR_DEPLOY";
        }
        if (text.contains("@Value") || text.contains("ConfigurationProperties") || text.contains("getProperty")) {
            return "CONFIG_USER";
        }
        if (text.contains("Mapping(") || text.contains("WebClient") || text.contains("RestTemplate")) {
            return "API_CLIENT";
        }
        if (candidate.keyword().contains("(")) {
            return "METHOD_CALLER";
        }
        if (candidate.keyword().equals(candidate.keyword().toUpperCase())) {
            return "CONSTANT_USER";
        }
        return "CLASS_USER";
    }

    /**
     * 根据候选类型给出粗略风险等级。
     *
     * @param candidate 候选影响点
     * @return 风险等级
     */
    private String riskLevel(ImpactCandidate candidate) {
        String relation = relationType(candidate);
        if (List.of("METHOD_CALLER", "CONFIG_USER", "API_CLIENT", "BUILD_OR_DEPLOY").contains(relation)) {
            return "HIGH";
        }
        if ("TEST".equals(relation)) {
            return "MEDIUM";
        }
        return "LOW";
    }

    /**
     * 根据候选类型生成验证建议。
     *
     * @param candidate 候选影响点
     * @return 建议动作列表
     */
    private List<String> suggestedActions(ImpactCandidate candidate) {
        String relation = relationType(candidate);
        return switch (relation) {
            case "TEST" -> List.of("Run or update this test because it references the changed symbol.");
            case "CONFIG_USER" -> List.of("Verify configuration binding, defaults, and startup behavior.");
            case "API_CLIENT" -> List.of("Run API contract or integration tests around this endpoint/client.");
            case "BUILD_OR_DEPLOY" -> List.of("Verify CI/CD, container, Helm, or Kubernetes configuration.");
            case "METHOD_CALLER" -> List.of("Run caller module tests and inspect behavior around this invocation.");
            default -> List.of("Review this reference and decide whether targeted tests are needed.");
        };
    }
}
