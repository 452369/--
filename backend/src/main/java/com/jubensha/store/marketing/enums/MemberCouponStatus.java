package com.jubensha.store.marketing.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 会员持有的券状态。
 */
@Getter
public enum MemberCouponStatus implements CodeEnum<String> {

    UNUSED("UNUSED", "未使用"),
    USED("USED", "已使用"),
    EXPIRED("EXPIRED", "已过期"),
    FROZEN("FROZEN", "已冻结");

    private final String code;
    private final String label;

    MemberCouponStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }

    public boolean usable() {
        return this == UNUSED;
    }
}
