package com.jubensha.store.dm.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * DM 等级。
 */
@Getter
public enum DmLevel implements CodeEnum<String> {

    JUNIOR("JUNIOR", "初级DM"),
    SENIOR("SENIOR", "高级DM"),
    EXPERT("EXPERT", "资深DM"),
    MASTER("MASTER", "金牌DM");

    private final String code;
    private final String label;

    DmLevel(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
