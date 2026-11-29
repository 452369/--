package com.jubensha.store.group.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 拼局成员状态。
 */
@Getter
public enum GroupMemberStatus implements CodeEnum<String> {

    JOINED("JOINED", "已报名"),
    PAID("PAID", "已支付"),
    QUIT("QUIT", "已退出"),
    REFUNDED("REFUNDED", "已退款");

    private final String code;
    private final String label;

    GroupMemberStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }

    /** 是否占用名额 */
    public boolean occupied() {
        return this == JOINED || this == PAID;
    }
}
