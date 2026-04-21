package com.example.configimpact.codeimpact.service;

import com.example.configimpact.codeimpact.model.ChangedFile;
import com.example.configimpact.codeimpact.model.ChangedSymbol;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.nodeTypes.NodeWithRange;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 从 Git diff 和变更文件中提取可搜索的变更符号。
 *
 * <p>该组件不做全仓库扫描，只处理 {@link GitDiffService} 返回的变更文件。
 * 对 Java 文件会优先从 diff 行中抽取公共类、方法、常量；如果 diff 信息不足，
 * 再读取当前变更文件本身，用 JavaParser 补充类和方法级符号。</p>
 */
@Component
public class ChangedSymbolExtractor {

    private static final Pattern JAVA_TYPE = Pattern.compile("\\b(class|interface|enum|record)\\s+([A-Z][A-Za-z0-9_]*)");
    private static final Pattern JAVA_METHOD = Pattern.compile("\\b(public|protected|private)\\s+(?:static\\s+)?(?:final\\s+)?[\\w<>\\[\\], ?]+\\s+([a-zA-Z_$][\\w$]*)\\s*\\(");
    private static final Pattern JAVA_CONSTANT = Pattern.compile("\\b([A-Z][A-Z0-9_]{2,})\\b");
    private static final Pattern SPRING_MAPPING = Pattern.compile("@(?:Get|Post|Put|Delete|Patch|Request)Mapping\\s*\\(([^)]*)\\)");
    private static final Pattern SPRING_PLACEHOLDER = Pattern.compile("\\$\\{([^}:]+)(?::[^}]*)?}");
    private static final Pattern PROPERTY_LINE = Pattern.compile("^\\s*([a-zA-Z0-9_.\\-]+)\\s*[:=]");
    private static final Pattern DIFF_HUNK = Pattern.compile("^@@ -\\d+(?:,\\d+)? \\+(\\d+)(?:,(\\d+))? @@.*");

    /**
     * 提取本次变更涉及的所有符号，并按类型、名称和文件去重。
     *
     * @param changedFiles 本次 Git diff 涉及的文件
     * @return 可用于定向搜索的变更符号
     */
    public List<ChangedSymbol> extract(List<ChangedFile> changedFiles) {
        Map<String, ChangedSymbol> symbols = new LinkedHashMap<>();
        for (ChangedFile file : changedFiles) {
            extractFromDiff(file).forEach(symbol -> symbols.putIfAbsent(key(symbol), symbol));
            if (file.path().endsWith(".java")) {
                extractFromJavaFile(file).forEach(symbol -> symbols.putIfAbsent(key(symbol), symbol));
            }
        }
        return new ArrayList<>(symbols.values());
    }

    /**
     * 只分析 unified diff 中的新增和删除行，提取变更处直接出现的符号。
     *
     * @param file 单个变更文件
     * @return 从 diff 行中发现的符号
     */
    private List<ChangedSymbol> extractFromDiff(ChangedFile file) {
        List<ChangedSymbol> symbols = new ArrayList<>();
        for (String rawLine : file.diffText().split("\\R")) {
            if (!rawLine.startsWith("+") && !rawLine.startsWith("-")) {
                continue;
            }
            if (rawLine.startsWith("+++") || rawLine.startsWith("---")) {
                continue;
            }
            String line = rawLine.substring(1).trim();
            symbols.addAll(extractJavaSymbols(file.path(), line));
            symbols.addAll(extractConfigSymbols(file.path(), line));
            symbols.addAll(extractApiSymbols(file.path(), line));
        }
        return symbols;
    }

    /**
     * 对 Java diff 行提取类、方法和常量符号。
     *
     * @param filePath 变更文件路径
     * @param line diff 中的一行源码
     * @return 当前行中的 Java 符号
     */
    private List<ChangedSymbol> extractJavaSymbols(String filePath, String line) {
        List<ChangedSymbol> symbols = new ArrayList<>();
        Matcher typeMatcher = JAVA_TYPE.matcher(line);
        while (typeMatcher.find()) {
            symbols.add(new ChangedSymbol("CLASS", typeMatcher.group(2), "", filePath, line));
        }
        Matcher methodMatcher = JAVA_METHOD.matcher(line);
        while (methodMatcher.find()) {
            String method = methodMatcher.group(2);
            if (!List.of("if", "for", "while", "switch", "catch").contains(method)) {
                symbols.add(new ChangedSymbol("METHOD", method, "", filePath, line));
            }
        }
        Matcher constantMatcher = JAVA_CONSTANT.matcher(line);
        while (constantMatcher.find()) {
            symbols.add(new ChangedSymbol("CONSTANT", constantMatcher.group(1), "", filePath, line));
        }
        return symbols;
    }

    /**
     * 对配置 diff 行提取配置 key 和 Spring placeholder。
     *
     * @param filePath 变更文件路径
     * @param line diff 中的一行配置或源码
     * @return 当前行中的配置符号
     */
    private List<ChangedSymbol> extractConfigSymbols(String filePath, String line) {
        List<ChangedSymbol> symbols = new ArrayList<>();
        Matcher placeholderMatcher = SPRING_PLACEHOLDER.matcher(line);
        while (placeholderMatcher.find()) {
            symbols.add(new ChangedSymbol("CONFIG_KEY", placeholderMatcher.group(1), "", filePath, line));
        }
        if (looksLikeConfigFile(filePath)) {
            Matcher propertyMatcher = PROPERTY_LINE.matcher(line);
            if (propertyMatcher.find()) {
                symbols.add(new ChangedSymbol("CONFIG_KEY", propertyMatcher.group(1), "", filePath, line));
            }
        }
        return symbols;
    }

    /**
     * 对 Spring MVC mapping 注解提取接口路径片段。
     *
     * @param filePath 变更文件路径
     * @param line diff 中的一行源码
     * @return 当前行中的 API 符号
     */
    private List<ChangedSymbol> extractApiSymbols(String filePath, String line) {
        List<ChangedSymbol> symbols = new ArrayList<>();
        Matcher mappingMatcher = SPRING_MAPPING.matcher(line);
        while (mappingMatcher.find()) {
            Matcher literalMatcher = Pattern.compile("\"([^\"]+)\"").matcher(mappingMatcher.group(1));
            while (literalMatcher.find()) {
                symbols.add(new ChangedSymbol("API_PATH", literalMatcher.group(1), "", filePath, line));
            }
        }
        return symbols;
    }

    /**
     * 当 diff 行没有明确暴露方法签名时，从变更 Java 文件中补充类和方法符号。
     *
     * <p>该方法只读取变更文件本身，不读取其他文件，因此仍满足“不全量扫描”的约束。</p>
     *
     * @param file 单个变更 Java 文件
     * @return 从当前 Java 文件补充出来的符号
     */
    private List<ChangedSymbol> extractFromJavaFile(ChangedFile file) {
        if (!Files.exists(file.absolutePath())) {
            return List.of();
        }
        List<LineRange> changedRanges = changedLineRanges(file.diffText());
        if (changedRanges.isEmpty()) {
            return List.of();
        }
        try {
            CompilationUnit unit = StaticJavaParser.parse(file.absolutePath());
            List<ChangedSymbol> symbols = new ArrayList<>();
            unit.findAll(ClassOrInterfaceDeclaration.class)
                    .stream()
                    .filter(type -> intersectsChangedRange(type, changedRanges))
                    .forEach(type -> symbols.add(new ChangedSymbol("CLASS", type.getNameAsString(), "", file.path(), type.getNameAsString())));
            unit.findAll(EnumDeclaration.class)
                    .stream()
                    .filter(type -> intersectsChangedRange(type, changedRanges))
                    .forEach(type -> symbols.add(new ChangedSymbol("CLASS", type.getNameAsString(), "", file.path(), type.getNameAsString())));
            unit.findAll(MethodDeclaration.class)
                    .stream()
                    .filter(method -> intersectsChangedRange(method, changedRanges))
                    .forEach(method -> symbols.add(new ChangedSymbol("METHOD", method.getNameAsString(), ownerOf(method), file.path(), method.getDeclarationAsString())));
            return symbols;
        } catch (Exception e) {
            return List.of(new ChangedSymbol("PARSE_WARNING", file.path(), "", file.path(), e.getMessage()));
        }
    }

    /**
     * 从 unified diff hunk 头中解析新文件的变更行号范围。
     *
     * <p>例如 {@code @@ -10,3 +20,5 @@} 表示新文件从第 20 行开始有 5 行上下文。
     * 这里用 hunk 范围做近似定位，只补充这些范围内的 Java 方法和类，避免把整个
     * 变更文件的所有方法都当成本次变更符号。</p>
     *
     * @param diffText 单个文件的 unified diff
     * @return 新文件中的 hunk 行号范围
     */
    private List<LineRange> changedLineRanges(String diffText) {
        List<LineRange> ranges = new ArrayList<>();
        for (String line : diffText.split("\\R")) {
            Matcher matcher = DIFF_HUNK.matcher(line);
            if (!matcher.matches()) {
                continue;
            }
            int start = Integer.parseInt(matcher.group(1));
            int count = matcher.group(2) == null ? 1 : Integer.parseInt(matcher.group(2));
            int end = Math.max(start, start + count - 1);
            ranges.add(new LineRange(start, end));
        }
        return ranges;
    }

    /**
     * 判断 JavaParser 节点是否和任一 diff hunk 行号范围相交。
     *
     * @param node 带源码范围的 JavaParser 节点
     * @param ranges diff hunk 行号范围
     * @return 如果节点和变更范围相交则返回 {@code true}
     */
    private boolean intersectsChangedRange(NodeWithRange<?> node, List<LineRange> ranges) {
        if (node.getRange().isEmpty()) {
            return false;
        }
        int begin = node.getRange().get().begin.line;
        int end = node.getRange().get().end.line;
        return ranges.stream().anyMatch(range -> range.intersects(begin, end));
    }

    /**
     * 简单的闭区间行号范围。
     *
     * @param start 起始行号，包含
     * @param end 结束行号，包含
     */
    private record LineRange(int start, int end) {

        /**
         * 判断给定行号区间是否和当前范围相交。
         *
         * @param otherStart 另一个区间起始行
         * @param otherEnd 另一个区间结束行
         * @return 如果两个闭区间相交则返回 {@code true}
         */
        boolean intersects(int otherStart, int otherEnd) {
            return otherStart <= end && otherEnd >= start;
        }
    }

    /**
     * 粗略判断某个文件是否是常见配置文件。
     *
     * @param filePath 仓库相对路径
     * @return 如果路径像配置文件则返回 {@code true}
     */
    private boolean looksLikeConfigFile(String filePath) {
        return filePath.endsWith(".yml")
                || filePath.endsWith(".yaml")
                || filePath.endsWith(".properties")
                || filePath.endsWith(".env")
                || filePath.contains("/config/")
                || filePath.contains("/helm/")
                || filePath.contains("/k8s/");
    }

    /**
     * 获取方法所属类名；无法识别时返回空字符串。
     *
     * @param method JavaParser 方法节点
     * @return 方法所属类名
     */
    private String ownerOf(MethodDeclaration method) {
        return method.findAncestor(ClassOrInterfaceDeclaration.class)
                .map(ClassOrInterfaceDeclaration::getNameAsString)
                .orElse("");
    }

    /**
     * 构造去重 key，避免同一个符号被 diff 和 JavaParser 重复加入。
     *
     * @param symbol 变更符号
     * @return 去重用字符串
     */
    private String key(ChangedSymbol symbol) {
        return symbol.type() + "|" + symbol.name() + "|" + symbol.owner() + "|" + symbol.filePath();
    }
}
