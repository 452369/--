package com.jubensha.store.dm.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 排班状态。
 */
@Getter
public enum ScheduleStatus implements CodeEnum<String> {

    FREE("FREE", "空闲"),
    ASSIGNED("ASSIGNED", "已排场"),
    LEAVE("LEAVE", "请假"),
    LOCKED("LOCKED", "已锁定");

    private final String code;
    private final String label;

    ScheduleStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }

    /** 该排班是否占用 DM 的时间（冲突检测依据） */
    public boolean occupies() {
        return this == ASSIGNED || this == LOCKED || this == LEAVE;
    }
}
