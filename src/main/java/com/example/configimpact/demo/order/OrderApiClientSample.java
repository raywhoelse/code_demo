package com.example.configimpact.demo.order;

import org.springframework.stereotype.Component;

/**
 * 订单 API 调用方样例。
 *
 * <p>真实项目中这里可能是 Feign Client、OpenFeign 接口、RestTemplate 或 WebClient。
 * demo 中用普通字符串常量表达接口路径，方便演示 controller 路径变更时，
 * 定向搜索可以找到 API 调用方。</p>
 */
@Component
public class OrderApiClientSample {

    /**
     * 创建订单接口路径。
     */
    public static final String CREATE_ORDER_PATH = "/demo/orders";

    /**
     * 订单预览接口路径模板。
     */
    public static final String PREVIEW_ORDER_PATH = "/demo/orders/{orderId}/preview";

    /**
     * 模拟构造订单预览 URL。
     *
     * @param orderId 订单号
     * @return 订单预览 URL
     */
    public String previewUrl(String orderId) {
        return PREVIEW_ORDER_PATH.replace("{orderId}", orderId);
    }
}
