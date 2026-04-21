package com.example.configimpact.analyzer;

import com.example.configimpact.model.DirectUsage;
import com.example.configimpact.model.UsageType;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.ArrayInitializerExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MemberValuePair;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class JavaUsageScanner {

    private static final Pattern SPRING_PLACEHOLDER = Pattern.compile("\\$\\{([^}:]+)(?::[^}]*)?}");

    /**
     * 扫描指定源码根目录下的所有 Java 文件，提取配置引用点。
     *
     * <p>当前 demo 只扫描源代码文本，不依赖编译产物或 classpath。
     * 因此它非常适合做轻量级 PR 分析；缺点是无法解析复杂类型关系，
     * 动态拼接配置 key 也只能在后续版本中做更高级处理。</p>
     *
     * @param sourceRoot Java 源码根目录，例如 {@code src/main/java}
     * @return 扫描得到的直接配置引用点列表；目录不存在时返回空列表
     */
    public List<DirectUsage> scan(Path sourceRoot) {
        if (!Files.exists(sourceRoot)) {
            return List.of();
        }
        try {
            List<Path> javaFiles;
            try (var stream = Files.walk(sourceRoot)) {
                javaFiles = stream.filter(path -> path.toString().endsWith(".java")).toList();
            }
            List<DirectUsage> usages = new ArrayList<>();
            for (Path javaFile : javaFiles) {
                usages.addAll(scanFile(javaFile));
            }
            return usages;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to scan Java source root: " + sourceRoot, e);
        }
    }

    /**
     * 扫描单个 Java 文件中的配置引用。
     *
     * <p>方法先用 JavaParser 把源码解析成 AST，然后分别执行
     * {@code @Value}、{@code @ConfigurationProperties}、
     * {@code Environment#getProperty} 和 {@code @ConditionalOnProperty}
     * 四类扫描。解析失败不会中断整个仓库扫描，而是返回一个解析错误引用点，
     * 便于报告提示该文件没有被正常分析。</p>
     *
     * @param javaFile 单个 Java 源文件路径
     * @return 当前文件内发现的配置引用点
     */
    private List<DirectUsage> scanFile(Path javaFile) {
        try {
            CompilationUnit unit = StaticJavaParser.parse(javaFile);
            List<DirectUsage> usages = new ArrayList<>();
            usages.addAll(scanValueAnnotations(unit, javaFile));
            usages.addAll(scanConfigurationProperties(unit, javaFile));
            usages.addAll(scanEnvironmentGetProperty(unit, javaFile));
            usages.addAll(scanConditionalOnProperty(unit, javaFile));
            return usages;
        } catch (Exception e) {
            return List.of(new DirectUsage(
                    "<parse-error>",
                    UsageType.ENVIRONMENT_GET_PROPERTY,
                    "<unknown>",
                    "<unknown>",
                    javaFile,
                    1,
                    "JavaParser failed: " + e.getMessage()
            ));
        }
    }

    /**
     * 扫描 {@code @Value("${...}")} 注解中的配置 key。
     *
     * <p>例如 {@code @Value("${payment.retry-count:3}")} 会提取出
     * {@code payment.retry-count}。当前实现只处理字符串字面量，
     * 不处理注解值通过常量间接引用的情况。</p>
     *
     * @param unit JavaParser 解析出的编译单元
     * @param javaFile 当前源码文件路径
     * @return {@code @Value} 产生的配置引用点
     */
    private List<DirectUsage> scanValueAnnotations(CompilationUnit unit, Path javaFile) {
        List<DirectUsage> usages = new ArrayList<>();
        for (AnnotationExpr annotation : unit.findAll(AnnotationExpr.class, this::isValueAnnotation)) {
            extractStringValues(annotation).stream()
                    .map(this::extractPlaceholderKey)
                    .flatMap(Optional::stream)
                    .forEach(key -> usages.add(usage(key, UsageType.VALUE_ANNOTATION,
                            annotation, javaFile, annotation.toString())));
        }
        return usages;
    }

    /**
     * 扫描 {@code @ConfigurationProperties} 配置绑定类。
     *
     * <p>该方法会先读取注解上的 {@code prefix} 或 {@code value}，
     * 然后根据类字段名推导具体配置 key。例如字段 {@code timeoutMillis}
     * 会和前缀 {@code payment} 拼成 {@code payment.timeout-millis}。
     * 当前 demo 只扫描当前类的直接字段；嵌套类、Map/List 泛型的精确展开
     * 可以作为后续增强。</p>
     *
     * @param unit JavaParser 解析出的编译单元
     * @param javaFile 当前源码文件路径
     * @return 配置属性绑定产生的引用点
     */
    private List<DirectUsage> scanConfigurationProperties(CompilationUnit unit, Path javaFile) {
        List<DirectUsage> usages = new ArrayList<>();
        for (ClassOrInterfaceDeclaration clazz : unit.findAll(ClassOrInterfaceDeclaration.class)) {
            Optional<AnnotationExpr> annotation = clazz.getAnnotations().stream()
                    .filter(this::isConfigurationPropertiesAnnotation)
                    .findFirst();
            if (annotation.isEmpty()) {
                continue;
            }
            String prefix = extractAnnotationString(annotation.get(), "prefix")
                    .or(() -> extractAnnotationString(annotation.get(), "value"))
                    .orElse("");
            if (prefix.isBlank()) {
                continue;
            }
            usages.add(usage(prefix, UsageType.CONFIGURATION_PROPERTIES,
                    clazz, javaFile, "@ConfigurationProperties prefix"));
            for (FieldDeclaration field : clazz.getFields()) {
                for (VariableDeclarator variable : field.getVariables()) {
                    String key = prefix + "." + ConfigKeyUtils.toKebabCase(variable.getNameAsString());
                    usages.add(usage(key, UsageType.CONFIGURATION_PROPERTIES,
                            field, javaFile, clazz.getNameAsString() + "." + variable.getNameAsString()));
                }
            }
        }
        return usages;
    }

    /**
     * 扫描通过 Spring {@code Environment} 读取配置的调用。
     *
     * <p>识别的方法包括 {@code getProperty}、{@code getRequiredProperty}
     * 和 {@code containsProperty}。当前实现只要方法名匹配且第一个参数是字符串字面量，
     * 就认为它是配置读取；生产级实现可以配合类型解析确认调用对象确实是
     * {@code Environment}。</p>
     *
     * @param unit JavaParser 解析出的编译单元
     * @param javaFile 当前源码文件路径
     * @return Environment API 产生的配置引用点
     */
    private List<DirectUsage> scanEnvironmentGetProperty(CompilationUnit unit, Path javaFile) {
        List<DirectUsage> usages = new ArrayList<>();
        for (MethodCallExpr call : unit.findAll(MethodCallExpr.class)) {
            String name = call.getNameAsString();
            if (!List.of("getProperty", "getRequiredProperty", "containsProperty").contains(name)) {
                continue;
            }
            if (call.getArguments().isEmpty() || !call.getArgument(0).isStringLiteralExpr()) {
                continue;
            }
            String key = call.getArgument(0).asStringLiteralExpr().getValue();
            usages.add(usage(key, UsageType.ENVIRONMENT_GET_PROPERTY, call, javaFile, call.toString()));
        }
        return usages;
    }

    /**
     * 扫描 {@code @ConditionalOnProperty} 条件装配注解。
     *
     * <p>这类配置变更风险较高，因为它可能改变 Bean 是否创建。
     * 方法会把 {@code prefix} 和 {@code name/value} 拼成完整配置 key，
     * 例如 {@code prefix="payment", name="enabled"} 会得到
     * {@code payment.enabled}。</p>
     *
     * @param unit JavaParser 解析出的编译单元
     * @param javaFile 当前源码文件路径
     * @return 条件装配注解产生的配置引用点
     */
    private List<DirectUsage> scanConditionalOnProperty(CompilationUnit unit, Path javaFile) {
        List<DirectUsage> usages = new ArrayList<>();
        for (AnnotationExpr annotation : unit.findAll(AnnotationExpr.class, this::isConditionalOnPropertyAnnotation)) {
            String prefix = extractAnnotationString(annotation, "prefix").orElse("");
            List<String> names = extractAnnotationStringList(annotation, "name");
            if (names.isEmpty()) {
                names = extractAnnotationStringList(annotation, "value");
            }
            for (String name : names) {
                String key = prefix.isBlank() ? name : prefix + "." + name;
                usages.add(usage(key, UsageType.CONDITIONAL_ON_PROPERTY,
                        annotation, javaFile, annotation.toString()));
            }
        }
        return usages;
    }

    /**
     * 判断一个注解是否是 Spring 的 {@code @Value}。
     *
     * @param annotation AST 中的注解节点
     * @return 注解简单名为 {@code Value} 时返回 {@code true}
     */
    private boolean isValueAnnotation(AnnotationExpr annotation) {
        return annotation.getNameAsString().equals("Value");
    }

    /**
     * 判断一个注解是否是 Spring Boot 的 {@code @ConfigurationProperties}。
     *
     * @param annotation AST 中的注解节点
     * @return 注解简单名为 {@code ConfigurationProperties} 时返回 {@code true}
     */
    private boolean isConfigurationPropertiesAnnotation(AnnotationExpr annotation) {
        return annotation.getNameAsString().equals("ConfigurationProperties");
    }

    /**
     * 判断一个注解是否是 Spring Boot 的 {@code @ConditionalOnProperty}。
     *
     * @param annotation AST 中的注解节点
     * @return 注解简单名为 {@code ConditionalOnProperty} 时返回 {@code true}
     */
    private boolean isConditionalOnPropertyAnnotation(AnnotationExpr annotation) {
        return annotation.getNameAsString().equals("ConditionalOnProperty");
    }

    /**
     * 从单值注解中提取字符串字面量。
     *
     * <p>例如 {@code @Value("${a.b}")} 属于单值注解，会返回
     * {@code ${a.b}}。普通注解属性形式不是本方法的处理范围。</p>
     *
     * @param annotation AST 中的注解节点
     * @return 注解中包含的字符串值列表；不匹配时返回空列表
     */
    private List<String> extractStringValues(AnnotationExpr annotation) {
        if (annotation.isSingleMemberAnnotationExpr()
                && annotation.asSingleMemberAnnotationExpr().getMemberValue().isStringLiteralExpr()) {
            return List.of(annotation.asSingleMemberAnnotationExpr().getMemberValue().asStringLiteralExpr().getValue());
        }
        return Collections.emptyList();
    }

    /**
     * 从 Spring 占位符表达式中提取配置 key。
     *
     * <p>支持 {@code ${key}} 和 {@code ${key:defaultValue}} 两种常见形式，
     * 返回冒号前面的配置 key。</p>
     *
     * @param value 注解中的原始字符串
     * @return 如果字符串中包含 Spring 占位符，返回配置 key；否则返回空
     */
    private Optional<String> extractPlaceholderKey(String value) {
        Matcher matcher = SPRING_PLACEHOLDER.matcher(value);
        if (matcher.find()) {
            return Optional.of(matcher.group(1));
        }
        return Optional.empty();
    }

    /**
     * 从注解属性中提取单个字符串值。
     *
     * <p>既支持 {@code @ConfigurationProperties("payment")} 这种单值注解，
     * 也支持 {@code @ConfigurationProperties(prefix = "payment")} 这种
     * 普通属性写法。</p>
     *
     * @param annotation AST 中的注解节点
     * @param attributeName 要读取的注解属性名，例如 {@code prefix} 或 {@code value}
     * @return 如果属性存在且是字符串字面量，返回字符串值
     */
    private Optional<String> extractAnnotationString(AnnotationExpr annotation, String attributeName) {
        if (attributeName.equals("value") && annotation.isSingleMemberAnnotationExpr()) {
            Expression value = annotation.asSingleMemberAnnotationExpr().getMemberValue();
            if (value.isStringLiteralExpr()) {
                return Optional.of(value.asStringLiteralExpr().getValue());
            }
        }
        if (!annotation.isNormalAnnotationExpr()) {
            return Optional.empty();
        }
        return annotation.asNormalAnnotationExpr().getPairs().stream()
                .filter(pair -> pair.getNameAsString().equals(attributeName))
                .map(MemberValuePair::getValue)
                .filter(Expression::isStringLiteralExpr)
                .map(expression -> expression.asStringLiteralExpr().getValue())
                .findFirst();
    }

    /**
     * 从注解属性中提取字符串列表。
     *
     * <p>用于读取 {@code @ConditionalOnProperty(name = {"a", "b"})}
     * 这类属性。方法同时支持单个字符串和数组初始化两种写法。</p>
     *
     * @param annotation AST 中的注解节点
     * @param attributeName 要读取的注解属性名，例如 {@code name} 或 {@code value}
     * @return 注解属性中的字符串列表；不存在或不是字符串时返回空列表
     */
    private List<String> extractAnnotationStringList(AnnotationExpr annotation, String attributeName) {
        if (!annotation.isNormalAnnotationExpr()) {
            return List.of();
        }
        Optional<Expression> value = annotation.asNormalAnnotationExpr().getPairs().stream()
                .filter(pair -> pair.getNameAsString().equals(attributeName))
                .map(MemberValuePair::getValue)
                .findFirst();
        if (value.isEmpty()) {
            return List.of();
        }
        Expression expression = value.get();
        if (expression.isStringLiteralExpr()) {
            return List.of(expression.asStringLiteralExpr().getValue());
        }
        if (expression.isArrayInitializerExpr()) {
            ArrayInitializerExpr array = expression.asArrayInitializerExpr();
            return array.getValues().stream()
                    .filter(Expression::isStringLiteralExpr)
                    .map(item -> item.asStringLiteralExpr().getValue())
                    .toList();
        }
        return List.of();
    }

    /**
     * 根据 AST 节点构造统一的配置引用记录。
     *
     * <p>该方法负责补齐引用类型、所在类、成员名、文件路径、行号和证据文本，
     * 让后续匹配、风险分级和报告渲染都使用同一种数据结构。</p>
     *
     * @param key 配置 key
     * @param type 配置引用类型
     * @param node 产生引用的 AST 节点
     * @param javaFile 当前源码文件路径
     * @param evidence 可展示给用户的证据文本
     * @return 标准化后的配置引用记录
     */
    private DirectUsage usage(String key, UsageType type, Node node, Path javaFile, String evidence) {
        return new DirectUsage(
                key,
                type,
                node.findAncestor(ClassOrInterfaceDeclaration.class).map(ClassOrInterfaceDeclaration::getNameAsString).orElse("<unknown>"),
                memberName(node),
                javaFile,
                node.getRange().map(range -> range.begin.line).orElse(1),
                evidence
        );
    }

    /**
     * 从 AST 节点向上查找最接近的成员名称。
     *
     * <p>如果节点位于字段变量上，返回字段名；如果只能定位到字段声明，
     * 返回字段声明中的第一个变量名；如果没有明确成员，则返回
     * {@code <class-or-method>} 作为占位。</p>
     *
     * @param node AST 节点
     * @return 推断出的成员名或占位名
     */
    private String memberName(Node node) {
        return node.findAncestor(VariableDeclarator.class)
                .map(VariableDeclarator::getNameAsString)
                .orElseGet(() -> node.findAncestor(FieldDeclaration.class)
                        .flatMap(field -> field.getVariable(0).getName().toString().describeConstable())
                        .orElse("<class-or-method>"));
    }
}
