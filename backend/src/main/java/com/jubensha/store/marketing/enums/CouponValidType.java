package com.jubensha.store.marketing.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 优惠券有效期类型。
 */
@Getter
public enum CouponValidType implements CodeEnum<String> {

    FIXED("FIXED", "固定区间"),
    RELATIVE("RELATIVE", "领取后N天");

    private final String code;
    private final String label;

    CouponValidType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
