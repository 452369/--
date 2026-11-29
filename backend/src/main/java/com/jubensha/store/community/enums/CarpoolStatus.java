package com.jubensha.store.community.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 拼车帖状态。
 */
@Getter
public enum CarpoolStatus implements CodeEnum<String> {

    RECRUITING("RECRUITING", "招募中"),
    FULL("FULL", "已满员"),
    CLOSED("CLOSED", "已关闭"),
    CANCELLED("CANCELLED", "已取消");

    private final String code;
    private final String label;

    CarpoolStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }

    public boolean open() {
        return this == RECRUITING;
    }
}
