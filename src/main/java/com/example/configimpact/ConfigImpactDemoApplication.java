package com.example.configimpact;

import com.example.configimpact.demo.PaymentProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(PaymentProperties.class)
public class ConfigImpactDemoApplication {

    /**
     * Spring Boot 应用入口。
     *
     * <p>这里启动的不只是示例支付业务，也包含配置影响分析接口。
     * {@link EnableConfigurationProperties} 会让 {@link PaymentProperties}
     * 参与 Spring Boot 配置绑定，从而给分析器提供一个真实的
     * {@code @ConfigurationProperties} 示例。</p>
     *
     * @param args 命令行启动参数，例如可以传入 {@code --server.port=18080}
     */
    public static void main(String[] args) {
        SpringApplication.run(ConfigImpactDemoApplication.class, args);
    }
}
