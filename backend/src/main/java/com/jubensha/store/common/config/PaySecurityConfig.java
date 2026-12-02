package com.jubensha.store.common.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.context.annotation.Configuration;

/**
 * 支付安全基线：生产环境禁止使用模拟支付通道。
 */
@Configuration
@RequiredArgsConstructor
public class PaySecurityConfig {

    private final Environment environment;

    @Value("${app.pay.channel}")
    private String channel;

    @PostConstruct
    public void checkProductionChannel() {
        for (String profile : environment.getActiveProfiles()) {
            if ("prod".equalsIgnoreCase(profile) && "mock".equalsIgnoreCase(channel)) {
                throw new IllegalStateException(
                        "生产环境(prod)禁止使用 mock 支付通道：请通过 PAY_CHANNEL 配置真实支付网关");
            }
        }
    }
}
