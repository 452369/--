package com.jubensha.store.session.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 场次状态。
 */
@Getter
public enum SessionStatus implements CodeEnum<String> {

    CONFIRMED("CONFIRMED", "已确认"),
    PLAYING("PLAYING", "进行中"),
    FINISHED("FINISHED", "已完成"),
    CANCELLED("CANCELLED", "已取消");

    private final String code;
    private final String label;

    SessionStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
