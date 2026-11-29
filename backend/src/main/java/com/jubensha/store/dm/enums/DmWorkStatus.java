package com.jubensha.store.dm.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * DM 在岗状态。
 */
@Getter
public enum DmWorkStatus implements CodeEnum<String> {

    ON_DUTY("ON_DUTY", "在岗"),
    OFF_DUTY("OFF_DUTY", "休息"),
    LEAVE("LEAVE", "休假");

    private final String code;
    private final String label;

    DmWorkStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
