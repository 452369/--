package com.jubensha.store.session.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 房间状态。
 */
@Getter
public enum RoomStatus implements CodeEnum<String> {

    DISABLED("DISABLED", "停用"),
    ENABLED("ENABLED", "启用"),
    MAINTAINING("MAINTAINING", "维护中");

    private final String code;
    private final String label;

    RoomStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
