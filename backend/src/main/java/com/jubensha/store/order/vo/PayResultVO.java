package com.jubensha.store.order.vo;

import com.jubensha.store.order.entity.Order;
import com.jubensha.store.order.entity.PaymentRecord;
import com.jubensha.store.order.enums.PaymentStatus;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 发起支付返回结果。
 *
 * <p>余额支付返回 {@code payStatus=SUCCESS}（已同步结算）；第三方渠道返回
 * {@code payStatus=PENDING} + {@code payParams}，订单仍处于待支付，等待网关异步回调。</p>
 */
@Data
public class PayResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long orderId;
    private String orderNo;
    /** 订单状态（PENDING_PAY / PAID ...） */
    private String orderStatus;
    private String paymentNo;
    private String channel;
    private BigDecimal amount;
    /** 支付流水状态（PENDING / SUCCESS） */
    private String payStatus;
    /** 前端拉起支付所需参数（渠道、交易号、幂等键等） */
    private Map<String, String> payParams;
    private LocalDateTime expireAt;

    /** 余额支付等同步结算场景 */
    public static PayResultVO paid(Order order, PaymentRecord payment) {
        PayResultVO vo = base(order, payment);
        vo.setPayStatus(PaymentStatus.SUCCESS.getCode());
        vo.setPayParams(Map.of());
        return vo;
    }

    /** 第三方渠道：仅预下单，订单不置为已支付 */
    public static PayResultVO pending(Order order, PaymentRecord payment) {
        PayResultVO vo = base(order, payment);
        vo.setPayStatus(PaymentStatus.PENDING.getCode());
        Map<String, String> params = new LinkedHashMap<>();
        params.put("channel", payment.getChannel() == null ? null : payment.getChannel().getCode());
        params.put("orderNo", order.getOrderNo());
        params.put("paymentNo", payment.getPaymentNo());
        params.put("tradeNo", payment.getThirdPartyNo());
        params.put("idempotentKey", payment.getIdempotentKey());
        params.put("amount", payment.getAmount() == null ? null : payment.getAmount().toPlainString());
        vo.setPayParams(params);
        return vo;
    }

    private static PayResultVO base(Order order, PaymentRecord payment) {
        PayResultVO vo = new PayResultVO();
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setOrderStatus(order.getStatus() == null ? null : order.getStatus().getCode());
        vo.setPaymentNo(payment.getPaymentNo());
        vo.setChannel(payment.getChannel() == null ? null : payment.getChannel().getCode());
        vo.setAmount(payment.getAmount());
        vo.setExpireAt(order.getExpireAt());
        return vo;
    }
}
