package com.example.configimpact.analyzer;

import com.example.configimpact.model.ChangeType;
import com.example.configimpact.model.ConfigChange;
import com.example.configimpact.model.DirectUsage;
import com.example.configimpact.model.RiskLevel;
import com.example.configimpact.model.UsageType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class RiskEngine {

    /**
     * 根据配置变更和引用情况评估风险等级。
     *
     * <p>这个 demo 使用规则引擎式的简单判断：删除配置、影响条件装配、
     * 数据源/Redis/Kafka/端口/凭证/开关类配置都归为高风险；
     * timeout、retry、pool、cache、url 等行为参数归为中风险；
     * 其余配置默认低风险。生产环境可以把这些规则外置成 YAML 或数据库配置。</p>
     *
     * @param change 配置项变更
     * @param usages 命中的源码引用点
     * @return 当前配置变更的风险等级
     */
    public RiskLevel evaluate(ConfigChange change, List<DirectUsage> usages) {
        String key = change.key().toLowerCase(Locale.ROOT);
        if (change.changeType() == ChangeType.REMOVED) {
            return RiskLevel.HIGH;
        }
        if (usages.stream().anyMatch(usage -> usage.usageType() == UsageType.CONDITIONAL_ON_PROPERTY)) {
            return RiskLevel.HIGH;
        }
        if (key.startsWith("spring.datasource")
                || key.startsWith("spring.redis")
                || key.startsWith("spring.kafka")
                || key.startsWith("server.")
                || key.contains("password")
                || key.contains("secret")
                || key.contains("token")
                || key.endsWith(".enabled")) {
            return RiskLevel.HIGH;
        }
        if (key.contains("timeout")
                || key.contains("retry")
                || key.contains("pool")
                || key.contains("cache")
                || key.contains("url")) {
            return RiskLevel.MEDIUM;
        }
        return RiskLevel.LOW;
    }

    /**
     * 根据风险等级和引用情况生成验证建议。
     *
     * <p>建议内容用于报告展示，也可以作为后续 AI 增强层的输入。
     * 当前实现是固定模板，后续可结合受影响 Controller、Job、Listener
     * 自动生成更贴近业务场景的测试清单。</p>
     *
     * @param change 配置项变更
     * @param usages 命中的源码引用点
     * @param riskLevel 已评估出的风险等级
     * @return 面向研发和测试人员的验证建议列表
     */
    public List<String> suggestions(ConfigChange change, List<DirectUsage> usages, RiskLevel riskLevel) {
        if (riskLevel == RiskLevel.HIGH) {
            return List.of(
                    "使用目标 profile 启动应用，确认 Bean 创建条件和配置绑定没有失败。",
                    "回归所有直接引用该配置的 Controller、Job、Listener 或外部客户端。",
                    "如果这是生产配置，建议在发布前增加启动检查或灰度验证。"
            );
        }
        if (riskLevel == RiskLevel.MEDIUM) {
            return List.of(
                    "验证相关业务流程的超时、重试、缓存或连接行为。",
                    "检查日志中是否出现配置绑定失败或默认值回退。"
            );
        }
        if (usages.isEmpty()) {
            return List.of("当前源码中没有找到直接引用，建议继续检查依赖 starter 的配置元数据。");
        }
        return List.of("执行一次基础冒烟测试即可。");
    }
}
