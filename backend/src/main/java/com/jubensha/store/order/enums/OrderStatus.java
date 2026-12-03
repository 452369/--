package com.jubensha.store.order.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 订单状态。
 *
 * <pre>
 *  待支付 PENDING_PAY ──支付成功──▶ 已支付 PAID ──场次完成──▶ 已完成 COMPLETED
 *        │                            │
 *        ├──超时/主动取消──▶ 已取消     ├─申请退款─▶ 退款中 REFUNDING
 *                                     │              ├─同意─▶ 已退款 REFUNDED
 *                                     │              └─拒绝/撤回─▶ PAID
 *                                     └──(门店直接退款)─▶ 已退款 REFUNDED
 * </pre>
 */
@Getter
public enum OrderStatus implements CodeEnum<String> {

    PENDING_PAY("PENDING_PAY", "待支付"),
    PAID("PAID", "已支付"),
    /** 退款申请审核中：名额暂不释放，审核通过才真正退款并释放名额 */
    REFUNDING("REFUNDING", "退款中"),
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

    /** 是否已经付过钱（可用于评价、统计、退款） */
    public boolean paid() {
        return this == PAID || this == REFUNDING || this == COMPLETED;
    }
}
