package com.jubensha.store.order.service.payment;

import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.order.enums.PayChannel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 支付网关路由。
 *
 * <p>按 {@code app.pay.channel} 配置装配唯一网关（mock / wechat），余额支付不走网关。
 * 这样「模拟支付」与「真实支付」互斥存在：生产配 wechat 后，MOCK 渠道请求会被明确拒绝，
 * 不存在「以为接了微信支付、实际还在走模拟」的事故。</p>
 */
@Component
public class PaymentGatewayFactory {

    private final Map<String, PaymentGateway> gateways;

    public PaymentGatewayFactory(List<PaymentGateway> gatewayList) {
        this.gateways = gatewayList.stream()
                .collect(Collectors.toMap(g -> g.channel().toUpperCase(), g -> g));
    }

    /**
     * 按支付渠道解析网关。
     *
     * @throws BizException 渠道未开通（如配置 mock 却请求 WECHAT）
     */
    public PaymentGateway resolve(PayChannel channel) {
        if (channel == PayChannel.BALANCE) {
            // 余额支付由调用方直接扣款，不经网关
            throw new BizException(ErrorCode.PARAM_ERROR, "余额支付无需第三方网关");
        }
        PaymentGateway gateway = gateways.get(channel.getCode());
        if (gateway == null) {
            throw new BizException(ErrorCode.PARAM_ERROR,
                    "「" + channel.getLabel() + "」渠道暂未开通，请选择其他支付方式");
        }
        return gateway;
    }

    /** 当前激活的网关渠道标识 */
    public String activeChannel() {
        return gateways.keySet().stream().findFirst().orElse("NONE");
    }
}
