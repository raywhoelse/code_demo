package com.example.configimpact.demo.order;

import org.springframework.stereotype.Service;

/**
 * 库存领域服务。
 *
 * <p>它被 {@link OrderApplicationService} 调用，用于演示 service 修改时
 * 可能影响同领域内的协作服务调用。</p>
 */
@Service
public class InventoryService {

    /**
     * 为订单预占库存。
     *
     * @param orderId 订单号
     * @return 是否预占成功
     */
    public boolean reserveStock(String orderId) {
        return orderId != null && !orderId.isBlank();
    }
}
