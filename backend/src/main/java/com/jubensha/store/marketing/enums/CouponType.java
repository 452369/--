package com.jubensha.store.marketing.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 优惠券类型。
 */
@Getter
public enum CouponType implements CodeEnum<String> {

    FULL_REDUCE("FULL_REDUCE", "满减券"),
    NEW_CUSTOMER("NEW_CUSTOMER", "新客券"),
    DISCOUNT("DISCOUNT", "折扣券"),
    CASH("CASH", "代金券");

    private final String code;
    private final String label;

    CouponType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }

    /** 是否为按比例折扣（需要 max_discount 上限保护） */
    public boolean percentage() {
        return this == DISCOUNT;
    }
}
