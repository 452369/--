package com.jubensha.store.order.service.payment;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * 模拟支付网关：本地开发/演示使用，行为与真实网关一致（同步返回交易号 + 异步回调）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.pay.channel", havingValue = "mock", matchIfMissing = true)
public class MockPaymentGateway implements PaymentGateway {

    @Override
    public String channel() {
        return "MOCK";
    }

    @Override
    public String prepay(String orderNo, BigDecimal amount) {
        String tradeNo = "MOCK" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        log.info("[模拟支付] 订单 {} 金额 {} 交易号 {}", orderNo, amount, tradeNo);
        return tradeNo;
    }

    @Override
    public boolean verifySign(String orderNo, BigDecimal amount, String idempotentKey, String sign) {
        // 模拟网关不校验签名；真实实现应使用 HMAC-SHA256 校验
        return true;
    }
}
