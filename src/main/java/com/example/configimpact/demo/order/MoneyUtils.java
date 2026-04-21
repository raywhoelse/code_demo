package com.example.configimpact.demo.order;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 金额计算公共方法集合。
 *
 * <p>这个类用于演示“公共方法变更”的影响范围。例如修改
 * {@link #applyDiscount(BigDecimal, BigDecimal)} 的四舍五入策略或折扣公式，
 * 分析器应该能找到所有调用该方法的 service、mapper 或测试。</p>
 */
public final class MoneyUtils {

    /**
     * 工具类不需要实例化。
     */
    private MoneyUtils() {
    }

    /**
     * 对金额应用折扣。
     *
     * @param amount 原始金额
     * @param discountRate 折扣比例，例如 {@code 0.10} 表示九折
     * @return 折扣后的金额，统一保留两位小数
     */
    public static BigDecimal applyDiscount(BigDecimal amount, BigDecimal discountRate) {
        BigDecimal discount = amount.multiply(discountRate);
        return amount.subtract(discount).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 统一金额小数位。
     *
     * @param amount 原始金额
     * @return 保留两位小数后的金额
     */
    public static BigDecimal normalizeAmount(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
