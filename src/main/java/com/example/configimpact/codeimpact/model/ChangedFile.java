package com.example.configimpact.codeimpact.model;

import java.nio.file.Path;

/**
 * Git diff 中的单个变更文件。
 *
 * @param path 仓库内相对路径，例如 {@code src/main/java/com/example/OrderService.java}
 * @param absolutePath 当前工作区中的绝对路径；删除文件可能不存在
 * @param changeType Git 变更类型，例如 {@code ADD}、{@code MODIFY}、{@code DELETE}
 * @param diffText 当前文件对应的 unified diff 文本
 */
public record ChangedFile(
        String path,
        Path absolutePath,
        String changeType,
        String diffText
) {
}
