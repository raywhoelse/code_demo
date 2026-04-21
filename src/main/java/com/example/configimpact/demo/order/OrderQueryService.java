package com.example.configimpact.demo.order;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * 订单查询服务。
 *
 * <p>这个服务也依赖订单应用服务，用来让“service 修改影响范围”不只命中 Controller，
 * 还可以命中另一个业务 Service。</p>
 */
@Service
public class OrderQueryService {

    private final OrderApplicationService orderApplicationService;

    /**
     * 创建订单查询服务。
     *
     * @param orderApplicationService 订单应用服务
     */
    public OrderQueryService(OrderApplicationService orderApplicationService) {
        this.orderApplicationService = orderApplicationService;
    }

    /**
     * 创建一个查询预览用的订单。
     *
     * @param orderId 订单号
     * @return 订单摘要
     */
    public OrderSummary previewOrder(String orderId) {
        OrderRequest request = new OrderRequest(orderId, "preview-customer", new BigDecimal("100.00"), OrderConstants.DEFAULT_CURRENCY);
        return orderApplicationService.createOrder(request);
    }
}
