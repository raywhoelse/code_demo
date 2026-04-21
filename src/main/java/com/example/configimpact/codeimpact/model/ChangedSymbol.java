package com.example.configimpact.codeimpact.model;

/**
 * 从本次 diff 中提取出的一个变更符号。
 *
 * @param type 符号类型，例如 {@code CLASS}、{@code METHOD}、{@code CONSTANT}、{@code CONFIG_KEY}
 * @param name 符号名称，例如 {@code OrderService}、{@code updateStatus}、{@code payment.retry-count}
 * @param owner 所属类或文件；无法识别时为空字符串
 * @param filePath 符号所在的仓库相对路径
 * @param evidence 从 diff 或源码中提取出的证据文本
 */
public record ChangedSymbol(
        String type,
        String name,
        String owner,
        String filePath,
        String evidence
) {
}
