package com.jubensha.store.group.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 拼局成员状态。
 */
@Getter
public enum GroupMemberStatus implements CodeEnum<String> {

    /** 已报名，待支付（报名即下单，支付前不锁定名额归属） */
    RESERVED("RESERVED", "待支付"),
    JOINED("JOINED", "已报名"),
    PAID("PAID", "已支付"),
    /** 已申请退款：视为退出拼局，名额已释放；审核中，不允许再次加入 */
    REFUNDING("REFUNDING", "退款中"),
    /** 支付超时被释放，名额已归还 */
    EXPIRED("EXPIRED", "已超时"),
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
        return this == RESERVED || this == JOINED || this == PAID;
    }

    /** 是否已支付（占位生效） */
    public boolean paid() {
        return this == PAID;
    }
}
