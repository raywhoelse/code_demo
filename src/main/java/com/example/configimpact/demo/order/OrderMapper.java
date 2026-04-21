package com.example.configimpact.demo.order;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 订单 DTO 转换器。
 *
 * <p>这个类同时引用了底层 DTO、公共常量和公共金额方法，方便演示底层结构变更
 * 如何影响 mapper 以及 mapper 的上游 service。</p>
 */
@Component
public class OrderMapper {

    /**
     * 把创建订单请求转换为订单摘要。
     *
     * @param request 创建订单请求 DTO
     * @param payableAmount 计算后的应付金额
     * @return 订单摘要 DTO
     */
    public OrderSummary toSummary(OrderRequest request, BigDecimal payableAmount) {
        return new OrderSummary(
                request.orderId(),
                request.customerId(),
                MoneyUtils.normalizeAmount(payableAmount),
                OrderConstants.STATUS_PENDING
        );
    }
}
