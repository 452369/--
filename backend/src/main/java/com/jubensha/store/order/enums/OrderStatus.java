package com.jubensha.store.order.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 订单状态。
 *
 * <pre>
 *  待支付 PENDING_PAY ──支付成功──▶ 已支付 PAID ──场次完成──▶ 已完成 COMPLETED
 *        │                            │
 *        ├──超时/主动取消──▶ 已取消     └──退款──▶ 已退款 REFUNDED
 * </pre>
 */
@Getter
public enum OrderStatus implements CodeEnum<String> {

    PENDING_PAY("PENDING_PAY", "待支付"),
    PAID("PAID", "已支付"),
    CANCELLED("CANCELLED", "已取消"),
    REFUNDED("REFUNDED", "已退款"),
    COMPLETED("COMPLETED", "已完成");

    private final String code;
    private final String label;

    OrderStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }

    /** 是否已经付过钱（可用于评价、统计） */
    public boolean paid() {
        return this == PAID || this == COMPLETED;
    }
}
