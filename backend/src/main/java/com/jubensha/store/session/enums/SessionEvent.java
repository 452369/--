package com.jubensha.store.session.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 场次状态机事件。
 */
@Getter
public enum SessionEvent implements CodeEnum<String> {

    START("START", "开场"),
    FINISH("FINISH", "结场"),
    CANCEL("CANCEL", "取消场次");

    private final String code;
    private final String label;

    SessionEvent(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
