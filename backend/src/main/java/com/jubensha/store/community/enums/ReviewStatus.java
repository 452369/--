package com.jubensha.store.community.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 评价审核状态。
 */
@Getter
public enum ReviewStatus implements CodeEnum<String> {

    PENDING("PENDING", "待审核"),
    APPROVED("APPROVED", "已通过"),
    REJECTED("REJECTED", "已拒绝");

    private final String code;
    private final String label;

    ReviewStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
