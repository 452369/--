package com.jubensha.store.order.service.payment;

import java.math.BigDecimal;

/**
 * 第三方支付网关抽象。
 *
 * <p>真实项目对接微信/支付宝时只需增加实现类；当前提供 {@link MockPaymentGateway}，
 * 使「下单 -> 支付 -> 回调 -> 幂等」全链路在无外部依赖下依然完整可测。</p>
 */
public interface PaymentGateway {

    /** 渠道标识 */
    String channel();

    /**
     * 发起支付，返回第三方交易号。
     *
     * @param orderNo 商户订单号
     * @param amount  金额
     * @return 第三方交易号；失败抛业务异常
     */
    String prepay(String orderNo, BigDecimal amount);

    /** 校验回调签名 */
    boolean verifySign(String orderNo, BigDecimal amount, String idempotentKey, String sign);

    /**
     * 原路退款。
     *
     * @param orderNo      商户订单号
     * @param amount       退款金额（扣除违约金后的实退金额）
     * @param thirdPartyNo 第三方交易号（支付时返回的）
     * @return 第三方退款单号
     */
    default String refund(String orderNo, BigDecimal amount, String thirdPartyNo) {
        throw new UnsupportedOperationException("当前渠道不支持在线退款");
    }
}
