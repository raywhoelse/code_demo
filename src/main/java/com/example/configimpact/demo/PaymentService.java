package com.example.configimpact.demo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

@Service
public class PaymentService {

    private final PaymentProperties paymentProperties;
    private final PaymentClient paymentClient;
    private final Environment environment;

    @Value("${payment.retry-count:3}")
    private int retryCount;

    /**
     * 创建支付业务服务。
     *
     * @param paymentProperties 通过 {@code @ConfigurationProperties} 绑定得到的支付配置
     * @param paymentClient 受 {@code payment.enabled} 条件控制的支付客户端
     * @param environment Spring 环境对象，用于演示通过 API 动态读取配置
     */
    public PaymentService(PaymentProperties paymentProperties,
                          PaymentClient paymentClient,
                          Environment environment) {
        this.paymentProperties = paymentProperties;
        this.paymentClient = paymentClient;
        this.environment = environment;
    }

    /**
     * 创建支付请求并返回模拟结果。
     *
     * <p>该方法同时演示三类配置影响：
     * {@code payment.region} 通过 {@code Environment#getProperty} 读取，
     * {@code payment.enabled} 和 {@code payment.timeout-millis} 通过
     * {@code PaymentProperties} 读取，{@code payment.retry-count} 通过
     * {@code @Value} 注入。</p>
     *
     * @param orderId 订单号
     * @return 模拟支付结果或支付关闭提示
     */
    public String createPayment(String orderId) {
        String region = environment.getProperty("payment.region", "cn");
        if (!paymentProperties.isEnabled()) {
            return "payment disabled in region " + region;
        }
        return paymentClient.pay(orderId) + ", timeout="
                + paymentProperties.getTimeoutMillis() + ", retry=" + retryCount;
    }
}
