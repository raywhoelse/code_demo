package com.example.configimpact.demo.order;

/**
 * 订单领域公共常量。
 *
 * <p>这个类用于演示“公共常量变更”的影响范围。例如把
 * {@link #STATUS_PAID} 的值从 {@code PAID} 改成 {@code PAY_SUCCESS}，
 * 分析器应该能通过定向搜索找到 Service、Mapper、Controller 或测试中
 * 对该常量和字符串值的使用点。</p>
 */
public final class OrderConstants {

    /**
     * 订单已支付状态。
     */
    public static final String STATUS_PAID = "PAID";

    /**
     * 订单待支付状态。
     */
    public static final String STATUS_PENDING = "PENDING";

    /**
     * 默认币种。
     */
    public static final String DEFAULT_CURRENCY = "CNY";

    /**
     * 工具类不需要实例化。
     */
    private OrderConstants() {
    }
}
