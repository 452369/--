package com.jubensha.store.script.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 剧本题材。
 */
@Getter
public enum ScriptCategory implements CodeEnum<String> {

    EMOTION("EMOTION", "情感沉浸"),
    HORROR("HORROR", "恐怖惊悚"),
    REASONING("REASONING", "硬核推理"),
    JOYFUL("JOYFUL", "欢乐机制"),
    HEALING("HEALING", "治愈成长"),
    MECHANISM("MECHANISM", "机制阵营"),
    HISTORY("HISTORY", "历史权谋");

    private final String code;
    private final String label;

    ScriptCategory(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }

    public static ScriptCategory of(String code) {
        for (ScriptCategory item : values()) {
            if (item.code.equalsIgnoreCase(code)) {
                return item;
            }
        }
        return null;
    }
}
