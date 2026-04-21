package com.example.configimpact.demo;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;

    /**
     * 创建支付接口控制器。
     *
     * @param paymentService 支付业务服务
     */
    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /**
     * 模拟支付接口入口。
     *
     * <p>后续如果做调用链传播，这个 Controller 方法可以作为
     * {@code PaymentService#createPayment} 的业务入口，用于报告“影响哪个接口”。</p>
     *
     * @param orderId 订单号
     * @return 模拟支付结果
     */
    @GetMapping("/{orderId}")
    public String pay(@PathVariable String orderId) {
        return paymentService.createPayment(orderId);
    }
}
