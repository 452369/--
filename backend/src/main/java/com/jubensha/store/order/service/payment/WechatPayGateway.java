package com.jubensha.store.order.service.payment;

import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 微信支付网关（骨架预留）。
 *
 * <p>仅当 {@code app.pay.channel=wechat} 时启用。当前未接入微信支付 SDK，
 * 任何支付请求都会得到明确的业务错误，而不是静默降级为模拟支付。</p>
 *
 * <p>正式接入路径（取得商户号后）：</p>
 * <ol>
 *   <li>引入 wechatpay-java（微信支付官方 SDK）</li>
 *   <li>在 .env 注入 MCH_ID / MCH_API_V3_KEY / 商户证书序列号与私钥</li>
 *   <li>prepay 调用 JSAPI/Native 下单，返回 prepay_id 或二维码链接</li>
 *   <li>verifySign 校验回调签名（平台证书 + APIv3 密钥），回调入口复用 /orders/payment/callback</li>
 * </ol>
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.pay.channel", havingValue = "wechat")
public class WechatPayGateway implements PaymentGateway {

    @Override
    public String channel() {
        return "WECHAT";
    }

    @Override
    public String prepay(String orderNo, BigDecimal amount) {
        // TODO 接入 wechatpay-java 后实现 JSAPI/Native 下单，返回 prepay_id / code_url
        throw new BizException(ErrorCode.PARAM_ERROR, "微信支付尚未完成商户号配置，暂时无法在线支付，请到店支付");
    }

    @Override
    public boolean verifySign(String orderNo, BigDecimal amount, String idempotentKey, String sign) {
        // TODO 平台证书验签
        throw new BizException(ErrorCode.ORDER_CALLBACK_SIGN_ERROR, "微信支付验签未接入");
    }

    @Override
    public String refund(String orderNo, BigDecimal amount, String thirdPartyNo) {
        // TODO 接入 wechatpay-java 后实现原路退款（refund 接口）
        throw new BizException(ErrorCode.PARAM_ERROR, "微信支付退款尚未完成商户号配置，请联系门店人工处理");
    }
}
