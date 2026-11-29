package com.jubensha.store.order.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 订单类型。
 */
@Getter
public enum OrderType implements CodeEnum<String> {

    GROUP("GROUP", "拼局订单"),
    FULL_CAR("FULL_CAR", "整车包场"),
    WALK_IN("WALK_IN", "散客开台");

    private final String code;
    private final String label;

    OrderType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
