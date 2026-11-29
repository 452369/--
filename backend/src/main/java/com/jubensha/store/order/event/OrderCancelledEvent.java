package com.jubensha.store.order.event;

import lombok.Getter;

/**
 * 订单取消/退款事件，用于回退拼局名额、券与积分。
 */
@Getter
public class OrderCancelledEvent {

    private final Long orderId;
    private final Long userId;
    private final Long groupId;
    private final boolean refund;

    public OrderCancelledEvent(Long orderId, Long userId, Long groupId, boolean refund) {
        this.orderId = orderId;
        this.userId = userId;
        this.groupId = groupId;
        this.refund = refund;
    }
}
