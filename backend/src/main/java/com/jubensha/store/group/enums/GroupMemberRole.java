package com.jubensha.store.group.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 拼局成员角色。
 */
@Getter
public enum GroupMemberRole implements CodeEnum<String> {

    LEADER("LEADER", "发起人"),
    MEMBER("MEMBER", "成员");

    private final String code;
    private final String label;

    GroupMemberRole(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
