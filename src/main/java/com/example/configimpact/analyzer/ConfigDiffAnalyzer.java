package com.example.configimpact.analyzer;

import com.example.configimpact.model.ChangeType;
import com.example.configimpact.model.ConfigChange;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component
public class ConfigDiffAnalyzer {

    private final ConfigFileParser configFileParser;

    /**
     * 创建配置差异分析器。
     *
     * @param configFileParser 配置文件解析器，用于把 YAML/properties 转成扁平 key-value
     */
    public ConfigDiffAnalyzer(ConfigFileParser configFileParser) {
        this.configFileParser = configFileParser;
    }

    /**
     * 比较两个配置文件，输出配置项级别的变更列表。
     *
     * <p>方法会先把旧文件和新文件都解析成 {@code Map<String, String>}，
     * 再合并两边所有 key，逐个判断新增、删除或修改。这样比直接读取
     * git 文本 diff 更稳定，因为 YAML 的层级结构会被统一展开成配置 key。</p>
     *
     * @param oldFile 旧版本配置文件路径
     * @param newFile 新版本配置文件路径
     * @return 按配置 key 汇总后的变更列表
     */
    public List<ConfigChange> compare(Path oldFile, Path newFile) {
        Map<String, String> oldConfig = configFileParser.parse(oldFile);
        Map<String, String> newConfig = configFileParser.parse(newFile);

        Set<String> keys = new LinkedHashSet<>();
        keys.addAll(oldConfig.keySet());
        keys.addAll(newConfig.keySet());

        List<ConfigChange> changes = new ArrayList<>();
        for (String key : keys) {
            String oldValue = oldConfig.get(key);
            String newValue = newConfig.get(key);
            if (!oldConfig.containsKey(key)) {
                changes.add(new ConfigChange(key, null, newValue, ChangeType.ADDED,
                        oldFile.toString(), newFile.toString()));
            } else if (!newConfig.containsKey(key)) {
                changes.add(new ConfigChange(key, oldValue, null, ChangeType.REMOVED,
                        oldFile.toString(), newFile.toString()));
            } else if (!Objects.equals(oldValue, newValue)) {
                changes.add(new ConfigChange(key, oldValue, newValue, ChangeType.MODIFIED,
                        oldFile.toString(), newFile.toString()));
            }
        }
        return changes;
    }
}
