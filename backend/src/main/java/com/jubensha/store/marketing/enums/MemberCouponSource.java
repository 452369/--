package com.jubensha.store.marketing.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 券的获取来源。
 */
@Getter
public enum MemberCouponSource implements CodeEnum<String> {

    SYSTEM("SYSTEM", "系统发放"),
    RECEIVE("RECEIVE", "主动领取"),
    EXCHANGE("EXCHANGE", "积分兑换");

    private final String code;
    private final String label;

    MemberCouponSource(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
