package com.example.configimpact.demo.order;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 订单应用服务测试样例。
 *
 * <p>这个测试类用于演示代码影响分析中的测试召回：修改
 * {@link OrderApplicationService#createOrder(OrderRequest)} 或 DTO 字段时，
 * 分析器应该能通过定向搜索找到这个测试。</p>
 */
class OrderApplicationServiceTest {

    /**
     * 验证订单创建主流程。
     */
    @Test
    void createsOrderSummary() {
        InventoryService inventoryService = new InventoryService();
        PricingService pricingService = new PricingService();
        OrderMapper orderMapper = new OrderMapper();
        OrderAuditService orderAuditService = new OrderAuditService();
        OrderApplicationService service = new OrderApplicationService(inventoryService, pricingService, orderMapper, orderAuditService);

        OrderRequest request = new OrderRequest("order-1", "customer-1", new BigDecimal("100.00"), OrderConstants.DEFAULT_CURRENCY);

        OrderSummary summary = service.createOrder(request);

        assertThat(summary.orderId()).isEqualTo("order-1");
        assertThat(summary.customerId()).isEqualTo("customer-1");
        assertThat(summary.status()).isEqualTo(OrderConstants.STATUS_PENDING);
    }
}
