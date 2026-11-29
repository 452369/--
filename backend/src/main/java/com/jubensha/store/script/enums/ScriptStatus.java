package com.jubensha.store.script.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 剧本状态。状态流转：DRAFT -> ON_SHELF <-> OFF_SHELF，ON_SHELF <-> MAINTAINING。
 */
@Getter
public enum ScriptStatus implements CodeEnum<String> {

    DRAFT("DRAFT", "草稿"),
    ON_SHELF("ON_SHELF", "已上架"),
    OFF_SHELF("OFF_SHELF", "已下架"),
    MAINTAINING("MAINTAINING", "维修中");

    private final String code;
    private final String label;

    ScriptStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }

    /** 是否允许被玩家预约 */
    public boolean bookable() {
        return this == ON_SHELF;
    }
}
