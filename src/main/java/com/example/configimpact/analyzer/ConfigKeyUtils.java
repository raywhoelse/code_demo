package com.example.configimpact.analyzer;

import java.util.Locale;

final class ConfigKeyUtils {

    /**
     * 工具类不需要被实例化。
     *
     * <p>构造器设为私有可以避免外部代码创建无意义对象，所有能力都通过静态方法提供。</p>
     */
    private ConfigKeyUtils() {
    }

    /**
     * 将配置 key 转换为 Spring Boot relaxed binding 的近似比较形态。
     *
     * <p>Spring Boot 允许 {@code payment.timeout-millis}、
     * {@code payment.timeoutMillis}、{@code PAYMENT_TIMEOUT_MILLIS}
     * 等写法绑定到同一个属性。这个 demo 通过小写化并去掉点、下划线、
     * 中划线和数组符号，得到一个适合比较的规整字符串。</p>
     *
     * @param key 原始配置 key，允许为 {@code null}
     * @return 规整后的 key；如果输入为 {@code null}，返回空字符串
     */
    static String relaxed(String key) {
        if (key == null) {
            return "";
        }
        return key.toLowerCase(Locale.ROOT).replaceAll("[._\\-\\[\\]]", "");
    }

    /**
     * 判断两个配置 key 在 relaxed binding 语义下是否相等。
     *
     * @param left 左侧配置 key
     * @param right 右侧配置 key
     * @return 如果两个 key 规整后完全一致，返回 {@code true}
     */
    static boolean relaxedEquals(String left, String right) {
        return relaxed(left).equals(relaxed(right));
    }

    /**
     * 判断一个配置 key 在 relaxed binding 语义下是否以前缀开头。
     *
     * <p>这个方法主要用于 {@code @ConfigurationProperties(prefix = "payment")}
     * 这种前缀级匹配：当变更项是 {@code payment.client.base-url} 时，
     * 它也应该被认为影响 {@code payment} 配置类。</p>
     *
     * @param key 完整配置 key
     * @param prefix 配置前缀
     * @return 如果规整后的完整 key 以规整后的前缀开头，返回 {@code true}
     */
    static boolean relaxedStartsWith(String key, String prefix) {
        return relaxed(key).startsWith(relaxed(prefix));
    }

    /**
     * 将 Java 字段名转换为配置文件常用的 kebab-case。
     *
     * <p>例如 {@code timeoutMillis} 会转换为 {@code timeout-millis}。
     * 这个转换用于从 {@code @ConfigurationProperties} 类的字段名推导配置 key。</p>
     *
     * @param javaName Java 字段名
     * @return kebab-case 形式的配置属性名
     */
    static String toKebabCase(String javaName) {
        return javaName.replaceAll("([a-z0-9])([A-Z])", "$1-$2").toLowerCase(Locale.ROOT);
    }
}
