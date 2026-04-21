package com.example.configimpact.demo;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "payment")
public class PaymentProperties {

    private boolean enabled;
    private int timeoutMillis;
    private Client client = new Client();

    /**
     * 判断支付功能是否启用。
     *
     * @return {@code true} 表示支付功能开启，{@code false} 表示支付功能关闭
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * 设置支付功能开关。
     *
     * @param enabled 来自 {@code payment.enabled} 的配置值
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * 获取支付调用超时时间。
     *
     * @return 来自 {@code payment.timeout-millis} 的毫秒级超时时间
     */
    public int getTimeoutMillis() {
        return timeoutMillis;
    }

    /**
     * 设置支付调用超时时间。
     *
     * @param timeoutMillis 来自 {@code payment.timeout-millis} 的毫秒级超时时间
     */
    public void setTimeoutMillis(int timeoutMillis) {
        this.timeoutMillis = timeoutMillis;
    }

    /**
     * 获取支付客户端相关配置。
     *
     * @return {@code payment.client.*} 配置绑定得到的客户端配置对象
     */
    public Client getClient() {
        return client;
    }

    /**
     * 设置支付客户端相关配置。
     *
     * @param client {@code payment.client.*} 配置绑定得到的客户端配置对象
     */
    public void setClient(Client client) {
        this.client = client;
    }

    public static class Client {
        private String baseUrl;

        /**
         * 获取支付服务基础地址。
         *
         * @return 来自 {@code payment.client.base-url} 的外部支付服务地址
         */
        public String getBaseUrl() {
            return baseUrl;
        }

        /**
         * 设置支付服务基础地址。
         *
         * @param baseUrl 来自 {@code payment.client.base-url} 的外部支付服务地址
         */
        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }
    }
}
