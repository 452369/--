package com.jubensha.store.group.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 拼局状态。
 *
 * <pre>
 *  待成团 WAITING_FORMING ──满员──▶ 已成团 FORMED ──生成订单──▶ 待支付 PENDING_PAY
 *        │                              │                              │
 *        ├──到截止时间未满员──▶ 已解散 DISSOLVED                       ├──全部支付成功──▶ 已锁定 LOCKED ──打完本──▶ 已完成 COMPLETED
 *        └──发起人/店长取消──▶ 已取消 CANCELLED ◀──────────────────────┘
 * </pre>
 */
@Getter
public enum GroupStatus implements CodeEnum<String> {

    WAITING_FORMING("WAITING_FORMING", "待成团"),
    FORMED("FORMED", "已成团"),
    PENDING_PAY("PENDING_PAY", "待支付"),
    LOCKED("LOCKED", "已锁定"),
    COMPLETED("COMPLETED", "已完成"),
    CANCELLED("CANCELLED", "已取消"),
    DISSOLVED("DISSOLVED", "已解散");

    private final String code;
    private final String label;

    GroupStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }

    /** 招募中：允许新玩家报名 */
    public boolean recruiting() {
        return this == WAITING_FORMING || this == FORMED;
    }

    /** 终态：不可再流转 */
    public boolean finished() {
        return this == COMPLETED || this == CANCELLED || this == DISSOLVED;
    }
}
