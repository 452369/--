package com.jubensha.store.member.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 积分流水类型。
 */
@Getter
public enum PointsFlowType implements CodeEnum<String> {

    EARN("EARN", "消费获得"),
    USE("USE", "积分抵扣"),
    REFUND("REFUND", "退还积分"),
    EXPIRE("EXPIRE", "过期扣减"),
    ADJUST("ADJUST", "人工调整");

    private final String code;
    private final String label;

    PointsFlowType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
