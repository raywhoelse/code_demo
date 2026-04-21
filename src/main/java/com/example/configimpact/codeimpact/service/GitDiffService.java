package com.example.configimpact.codeimpact.service;

import com.example.configimpact.codeimpact.model.ChangedFile;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.diff.DiffFormatter;
import org.eclipse.jgit.diff.RawTextComparator;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.ObjectReader;
import org.eclipse.jgit.treewalk.CanonicalTreeParser;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

/**
 * 基于 JGit 读取本次提交范围内的文件级 diff。
 *
 * <p>这里选择 JGit 而不是 shell 命令，是为了让服务在 CI、容器和本地运行时行为更稳定。
 * 该服务只读取 {@code baseRef..headRef} 涉及的 diff，不会遍历和解析整个仓库。</p>
 */
@Service
public class GitDiffService {

    /**
     * 读取两个 Git 引用之间的变更文件列表和每个文件的 unified diff。
     *
     * @param repoPath 仓库本地路径
     * @param baseRef 对比基线引用
     * @param headRef 对比目标引用
     * @return 本次变更涉及的文件列表
     */
    public List<ChangedFile> diff(Path repoPath, String baseRef, String headRef) {
        try (Git git = Git.open(repoPath.toFile());
             ObjectReader reader = git.getRepository().newObjectReader();
             ByteArrayOutputStream output = new ByteArrayOutputStream();
             DiffFormatter formatter = new DiffFormatter(output)) {

            ObjectId baseTree = git.getRepository().resolve(baseRef + "^{tree}");
            ObjectId headTree = git.getRepository().resolve(headRef + "^{tree}");
            if (baseTree == null || headTree == null) {
                throw new IllegalArgumentException("Cannot resolve Git refs: " + baseRef + " -> " + headRef);
            }

            CanonicalTreeParser oldTree = new CanonicalTreeParser();
            oldTree.reset(reader, baseTree);
            CanonicalTreeParser newTree = new CanonicalTreeParser();
            newTree.reset(reader, headTree);

            formatter.setRepository(git.getRepository());
            formatter.setDiffComparator(RawTextComparator.DEFAULT);
            formatter.setDetectRenames(true);

            return formatter.scan(oldTree, newTree).stream()
                    .map(entry -> {
                        output.reset();
                        try {
                            formatter.format(entry);
                        } catch (Exception e) {
                            throw new IllegalStateException("Failed to format diff for " + entry.getNewPath(), e);
                        }
                        String path = entry.getNewPath().equals("/dev/null") ? entry.getOldPath() : entry.getNewPath();
                        return new ChangedFile(
                                path,
                                repoPath.resolve(path),
                                entry.getChangeType().name(),
                                output.toString(StandardCharsets.UTF_8)
                        );
                    })
                    .toList();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to read git diff from " + repoPath, e);
        }
    }
}
