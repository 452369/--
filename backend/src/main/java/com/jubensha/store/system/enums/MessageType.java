package com.jubensha.store.system.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 站内消息类型。
 */
@Getter
public enum MessageType implements CodeEnum<String> {

    GROUP_FORMED("GROUP_FORMED", "拼局成团"),
    GROUP_JOIN("GROUP_JOIN", "拼局报名"),
    GROUP_PAY_REMIND("GROUP_PAY_REMIND", "待支付提醒"),
    GROUP_MEMBER_DROP("GROUP_MEMBER_DROP", "拼局成员掉队"),
    GROUP_DISSOLVED("GROUP_DISSOLVED", "拼局解散"),
    ORDER_PAID("ORDER_PAID", "订单支付"),
    ORDER_REFUNDED("ORDER_REFUNDED", "订单退款"),
    REFUND_APPLY("REFUND_APPLY", "退款申请"),
    SESSION_REMIND("SESSION_REMIND", "开场提醒"),
    COUPON_EXPIRE("COUPON_EXPIRE", "优惠券到期"),
    SYSTEM("SYSTEM", "系统通知");

    private final String code;
    private final String label;

    MessageType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
