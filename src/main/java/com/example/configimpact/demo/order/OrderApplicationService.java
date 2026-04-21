package com.example.configimpact.demo.order;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * 订单应用服务。
 *
 * <p>这是“service 修改影响范围”的主案例。它被 {@link OrderController}、
 * {@link SettlementService} 和 {@link OrderQueryService} 调用；同时它内部又依赖
 * {@link InventoryService}、{@link PricingService}、{@link OrderMapper} 和
 * {@link OrderAuditService}。因此修改这个类的公共方法时，分析器应该能找到上下游影响。</p>
 */
@Service
public class OrderApplicationService {

    private final InventoryService inventoryService;
    private final PricingService pricingService;
    private final OrderMapper orderMapper;
    private final OrderAuditService orderAuditService;

    /**
     * 创建订单应用服务。
     *
     * @param inventoryService 库存服务
     * @param pricingService 价格服务
     * @param orderMapper 订单 DTO 转换器
     * @param orderAuditService 订单审计服务
     */
    public OrderApplicationService(InventoryService inventoryService,
                                   PricingService pricingService,
                                   OrderMapper orderMapper,
                                   OrderAuditService orderAuditService) {
        this.inventoryService = inventoryService;
        this.pricingService = pricingService;
        this.orderMapper = orderMapper;
        this.orderAuditService = orderAuditService;
    }

    /**
     * 创建订单。
     *
     * <p>如果修改这个方法的签名、返回值或业务逻辑，影响范围应该至少包括：
     * Controller、结算服务、查询服务、DTO、Mapper、库存和价格服务。</p>
     *
     * @param request 创建订单请求 DTO
     * @return 订单摘要 DTO
     */
    public OrderSummary createOrder(OrderRequest request) {
        boolean reserved = inventoryService.reserveStock(request.orderId());
        if (!reserved) {
            return new OrderSummary(request.orderId(), request.customerId(), BigDecimal.ZERO, "FAILED");
        }

        BigDecimal payableAmount = pricingService.calculatePayableAmount(request);
        OrderSummary summary = orderMapper.toSummary(request, payableAmount);
        orderAuditService.recordCreated(summary);
        return summary;
    }

    /**
     * 标记订单已支付。
     *
     * <p>这个方法用于演示公共业务方法被其他 service 调用的场景。
     * {@link SettlementService} 会调用它完成结算后的状态更新。</p>
     *
     * @param summary 原始订单摘要
     * @return 已支付状态的订单摘要
     */
    public OrderSummary markPaid(OrderSummary summary) {
        return new OrderSummary(
                summary.orderId(),
                summary.customerId(),
                summary.payableAmount(),
                OrderConstants.STATUS_PAID
        );
    }
}
