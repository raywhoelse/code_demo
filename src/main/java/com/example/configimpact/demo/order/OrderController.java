package com.example.configimpact.demo.order;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 订单接口控制器。
 *
 * <p>这个类用于演示“controller 变更”的影响范围。例如修改
 * {@code /demo/orders} 路径、请求 DTO 或返回 DTO 时，分析器应该能找到
 * API 客户端样例、Service 调用和 DTO 引用。</p>
 */
@RestController
@RequestMapping("/demo/orders")
public class OrderController {

    private final OrderApplicationService orderApplicationService;
    private final OrderQueryService orderQueryService;

    /**
     * 创建订单控制器。
     *
     * @param orderApplicationService 订单应用服务
     * @param orderQueryService 订单查询服务
     */
    public OrderController(OrderApplicationService orderApplicationService,
                           OrderQueryService orderQueryService) {
        this.orderApplicationService = orderApplicationService;
        this.orderQueryService = orderQueryService;
    }

    /**
     * 创建订单接口。
     *
     * @param request 创建订单请求 DTO
     * @return 订单摘要 DTO
     */
    @PostMapping
    public OrderSummary create(@RequestBody OrderRequest request) {
        return orderApplicationService.createOrder(request);
    }

    /**
     * 查询订单预览接口。
     *
     * @param orderId 订单号
     * @return 订单摘要 DTO
     */
    @GetMapping("/{orderId}/preview")
    public OrderSummary preview(@PathVariable String orderId) {
        return orderQueryService.previewOrder(orderId);
    }
}
