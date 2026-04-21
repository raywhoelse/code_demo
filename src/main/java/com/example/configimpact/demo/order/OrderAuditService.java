package com.example.configimpact.demo.order;

import org.springframework.stereotype.Service;

/**
 * 订单审计服务。
 *
 * <p>这个服务被订单主流程调用，用于演示一个 service 修改可能影响其他协作服务。</p>
 */
@Service
public class OrderAuditService {

    /**
     * 记录订单创建审计。
     *
     * @param summary 订单摘要
     */
    public void recordCreated(OrderSummary summary) {
        if (OrderConstants.STATUS_PENDING.equals(summary.status())) {
            System.out.println("audit order created: " + summary.orderId());
        }
    }
}
