package com.example.configimpact.demo.order;

import org.springframework.stereotype.Service;

/**
 * 结算服务。
 *
 * <p>这个服务会调用 {@link OrderApplicationService#markPaid(OrderSummary)}，
 * 用于演示“一个 service 的公共方法被另一个 service 调用”时的影响范围。</p>
 */
@Service
public class SettlementService {

    private final OrderApplicationService orderApplicationService;

    /**
     * 创建结算服务。
     *
     * @param orderApplicationService 订单应用服务
     */
    public SettlementService(OrderApplicationService orderApplicationService) {
        this.orderApplicationService = orderApplicationService;
    }

    /**
     * 完成订单结算。
     *
     * @param summary 待结算订单摘要
     * @return 已支付订单摘要
     */
    public OrderSummary settle(OrderSummary summary) {
        return orderApplicationService.markPaid(summary);
    }
}
