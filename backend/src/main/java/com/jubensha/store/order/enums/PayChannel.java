package com.jubensha.store.order.enums;

import com.jubensha.store.common.enums.CodeEnum;
import lombok.Getter;

/**
 * 支付渠道。
 */
@Getter
public enum PayChannel implements CodeEnum<String> {

    BALANCE("BALANCE", "储值余额"),
    WECHAT("WECHAT", "微信支付"),
    ALIPAY("ALIPAY", "支付宝"),
    CASH("CASH", "现金/前台"),
    MOCK("MOCK", "模拟支付");

    private final String code;
    private final String label;

    PayChannel(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @Override
    public String getValue() {
        return code;
    }
}
