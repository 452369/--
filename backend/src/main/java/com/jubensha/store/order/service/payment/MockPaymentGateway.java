package com.jubensha.store.order.service.payment;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.UUID;

/**
 * 模拟支付网关：本地开发/演示使用，行为与真实网关一致（同步返回交易号 + 异步回调）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.pay.channel", havingValue = "mock", matchIfMissing = true)
public class MockPaymentGateway implements PaymentGateway {

    @Value("${app.pay.callback-secret}")
    private String callbackSecret;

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
        if (sign == null || sign.isBlank()) {
            return false;
        }
        try {
            return sign(orderNo, amount, idempotentKey).equalsIgnoreCase(sign);
        } catch (Exception e) {
            log.error("[模拟支付] 回调验签失败", e);
            return false;
        }
    }

    /**
     * 生成回调签名（payload = orderNo|amount|idempotentKey，HmacSHA256）。
     * <p>本地模拟确认接口用它代替真实网关的签名服务，保证验签逻辑只有一份实现。</p>
     */
    public String sign(String orderNo, BigDecimal amount, String idempotentKey) {
        try {
            String payload = orderNo + "|" + amount.toPlainString() + "|" + idempotentKey;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(callbackSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("模拟支付签名生成失败", e);
        }
    }

    /** 模拟原路退款：与真实网关行为一致（同步返回退款单号），方便本地演示完整退款链路 */
    @Override
    public String refund(String orderNo, BigDecimal amount, String thirdPartyNo) {
        String refundNo = "MOCKR" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        log.info("[模拟退款] 订单 {} 金额 {} 原交易号 {} -> 退款单号 {}", orderNo, amount, thirdPartyNo, refundNo);
        return refundNo;
    }
}
