package com.example.configimpact.demo.order;

import java.math.BigDecimal;

/**
 * 创建订单接口的请求 DTO。
 *
 * <p>这个 record 用于演示“底层 DTO 变更”的影响范围。例如新增、删除或改名
 * {@code customerId}、{@code amount}、{@code currency} 这类字段时，
 * 分析器应该能找到 Controller、Service、Mapper、客户端样例等引用位置。</p>
 *
 * @param orderId 订单号
 * @param customerId 客户号
 * @param amount 订单金额
 * @param currency 币种
 */
public record OrderRequest(
        String orderId,
        String customerId,
        BigDecimal amount,
        String currency
) {
}
