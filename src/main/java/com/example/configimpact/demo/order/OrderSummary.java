package com.example.configimpact.demo.order;

import java.math.BigDecimal;

/**
 * 订单处理后的摘要 DTO。
 *
 * <p>这个 DTO 被多个 service 和 controller 返回使用，用于演示底层返回对象变更时
 * 会影响哪些上层接口、聚合服务和调用方。</p>
 *
 * @param orderId 订单号
 * @param customerId 客户号
 * @param payableAmount 应付金额
 * @param status 订单状态
 */
public record OrderSummary(
        String orderId,
        String customerId,
        BigDecimal payableAmount,
        String status
) {
}
