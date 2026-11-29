package com.jubensha.store.member.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 储值流水类型。所有余额变更必须落流水，禁止直接改余额。
 */
@Getter
public enum BalanceFlowType implements CodeEnum<String> {

    RECHARGE("RECHARGE", "充值"),
    GIFT("GIFT", "赠送"),
    CONSUME("CONSUME", "消费扣款"),
    REFUND("REFUND", "退款返还"),
    ADJUST("ADJUST", "人工调整");

    private final String code;
    private final String label;

    BalanceFlowType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }

    /** 是否为收入方向 */
    public boolean income() {
        return this == RECHARGE || this == GIFT || this == REFUND;
    }
}
