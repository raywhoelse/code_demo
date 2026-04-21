package com.example.configimpact.demo.order;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * 价格领域服务。
 *
 * <p>它调用 {@link MoneyUtils#applyDiscount(BigDecimal, BigDecimal)}，
 * 用于演示公共方法变更时如何影响多个业务服务。</p>
 */
@Service
public class PricingService {

    private static final BigDecimal VIP_DISCOUNT_RATE = new BigDecimal("0.10");

    /**
     * 计算订单应付金额。
     *
     * @param request 创建订单请求 DTO
     * @return 应付金额
     */
    public BigDecimal calculatePayableAmount(OrderRequest request) {
        if (OrderConstants.DEFAULT_CURRENCY.equals(request.currency())) {
            return MoneyUtils.applyDiscount(request.amount(), VIP_DISCOUNT_RATE);
        }

        return MoneyUtils.normalizeAmount(request.amount());
    }
}
