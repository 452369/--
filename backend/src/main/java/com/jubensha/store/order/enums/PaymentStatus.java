package com.jubensha.store.order.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 支付/退款流水状态。
 */
@Getter
public enum PaymentStatus implements CodeEnum<String> {

    PENDING("PENDING", "处理中"),
    SUCCESS("SUCCESS", "成功"),
    FAIL("FAIL", "失败"),
    REFUNDED("REFUNDED", "已退款");

    private final String code;
    private final String label;

    PaymentStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
