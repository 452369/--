package com.jubensha.store.script.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 剧本状态/损坏记录类型。
 */
@Getter
public enum ScriptRecordType implements CodeEnum<String> {

    PUBLISH("PUBLISH", "上架"),
    UNPUBLISH("UNPUBLISH", "下架"),
    DAMAGE("DAMAGE", "损坏登记"),
    REPAIR("REPAIR", "维修完成"),
    STOCK_CHANGE("STOCK_CHANGE", "库存变更");

    private final String code;
    private final String label;

    ScriptRecordType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
