package com.jubensha.store.order.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 订单状态机事件。
 */
@Getter
public enum OrderEvent implements CodeEnum<String> {

    PAY("PAY", "支付成功"),
    CANCEL("CANCEL", "取消订单"),
    TIMEOUT("TIMEOUT", "超时关闭"),
    REFUND("REFUND", "退款"),
    REFUND_APPLY("REFUND_APPLY", "申请退款"),
    REFUND_REJECT("REFUND_REJECT", "拒绝退款/撤回"),
    FINISH("FINISH", "场次完成");

    private final String code;
    private final String label;

    OrderEvent(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
