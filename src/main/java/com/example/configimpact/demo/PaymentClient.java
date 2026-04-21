package com.example.configimpact.demo;

public class PaymentClient {

    private final String endpoint;

    /**
     * 创建支付客户端。
     *
     * @param endpoint 支付服务地址，来源于 {@code payment.client.base-url}
     */
    public PaymentClient(String endpoint) {
        this.endpoint = endpoint;
    }

    /**
     * 模拟调用外部支付服务。
     *
     * <p>demo 中没有真实 HTTP 调用，只返回一段字符串来说明订单会通过哪个
     * endpoint 发起支付。真实项目里这里通常会是 Feign、RestTemplate 或 WebClient。</p>
     *
     * @param orderId 订单号
     * @return 模拟支付结果
     */
    public String pay(String orderId) {
        return "paid:" + orderId + " via " + endpoint;
    }
}
