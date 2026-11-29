package com.jubensha.store.order.event;

import lombok.Getter;

import java.math.BigDecimal;

/**
 * 订单支付成功事件。
 *
 * <p>拼局、会员、统计等模块通过事件订阅解耦，避免 OrderService 反向依赖 GroupService 造成循环引用。</p>
 */
@Getter
public class OrderPaidEvent {

    private final Long orderId;
    private final String orderNo;
    private final Long userId;
    private final Long groupId;
    private final Long scriptId;
    private final Long sessionId;
    private final BigDecimal payAmount;
    private final Integer playerCount;

    public OrderPaidEvent(Long orderId, String orderNo, Long userId, Long groupId, Long scriptId,
                          Long sessionId, BigDecimal payAmount, Integer playerCount) {
        this.orderId = orderId;
        this.orderNo = orderNo;
        this.userId = userId;
        this.groupId = groupId;
        this.scriptId = scriptId;
        this.sessionId = sessionId;
        this.payAmount = payAmount;
        this.playerCount = playerCount;
    }
}
