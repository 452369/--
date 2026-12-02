package com.jubensha.store.group.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 拼局状态机事件。
 */
@Getter
public enum GroupEvent implements CodeEnum<String> {

    FORM_FULL("FORM_FULL", "满员成团"),
    CREATE_ORDER("CREATE_ORDER", "生成订单"),
    PAY_SUCCESS("PAY_SUCCESS", "全部支付成功"),
    MEMBER_DROP("MEMBER_DROP", "成员掉队释放名额"),
    LOCK_MANUAL("LOCK_MANUAL", "手动锁局"),
    CONVERT_FULL_CAR("CONVERT_FULL_CAR", "转整车预约"),
    FINISH("FINISH", "场次完成"),
    CANCEL("CANCEL", "取消"),
    DISSOLVE("DISSOLVE", "解散");

    private final String code;
    private final String label;

    GroupEvent(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
