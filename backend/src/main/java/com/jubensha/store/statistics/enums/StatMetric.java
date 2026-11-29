package com.jubensha.store.statistics.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 统计指标（趋势图 / 概览卡片使用），避免前端传中文或魔法字符串。
 */
@Getter
public enum StatMetric implements CodeEnum<String> {

    REVENUE("REVENUE", "营业额"),
    ORDER_COUNT("ORDER_COUNT", "订单数"),
    SESSION_COUNT("SESSION_COUNT", "场次数"),
    OCCUPANCY_RATE("OCCUPANCY_RATE", "上座率"),
    NEW_MEMBER("NEW_MEMBER", "新增会员"),
    REPEAT_RATE("REPEAT_RATE", "复购率");

    private final String code;
    private final String label;

    StatMetric(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }

    public static StatMetric of(String code) {
        for (StatMetric item : values()) {
            if (item.code.equalsIgnoreCase(code)) {
                return item;
            }
        }
        return REVENUE;
    }
}
