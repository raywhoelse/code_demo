package com.example.configimpact.demo;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(prefix = "payment", name = "enabled", havingValue = "true")
public class PaymentAutoConfiguration {

    /**
     * 当 {@code payment.enabled=true} 时创建支付客户端 Bean。
     *
     * <p>这个方法故意使用 {@code @ConditionalOnProperty}，
     * 用来演示配置变更可能影响 Bean 是否创建。分析器会识别
     * {@code payment.enabled} 对当前配置类的影响。</p>
     *
     * @param paymentProperties 由 {@code payment.*} 配置绑定得到的支付配置对象
     * @return 支付客户端 Bean
     */
    @Bean
    public PaymentClient paymentClient(PaymentProperties paymentProperties) {
        return new PaymentClient(paymentProperties.getClient().getBaseUrl());
    }
}
