package com.jubensha.store.marketing.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 优惠券适用范围。
 */
@Getter
public enum CouponScopeType implements CodeEnum<String> {

    ALL("ALL", "全场通用"),
    SCRIPT("SCRIPT", "指定剧本"),
    CATEGORY("CATEGORY", "指定题材");

    private final String code;
    private final String label;

    CouponScopeType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
