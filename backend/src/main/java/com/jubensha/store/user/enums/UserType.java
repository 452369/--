package com.jubensha.store.user.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 用户类型（用于前端区分跳转：玩家端还是管理端）。
 */
@Getter
public enum UserType implements CodeEnum<String> {

    PLAYER("PLAYER", "玩家"),
    DM("DM", "剧本主持人"),
    STAFF("STAFF", "店员"),
    MANAGER("MANAGER", "店长"),
    ADMIN("ADMIN", "管理员");

    private final String code;
    private final String label;

    UserType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
