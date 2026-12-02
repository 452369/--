package com.jubensha.store.order.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 核销结果：门店扫码/输码后展示给店员确认。
 */
@Data
public class CheckinResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long orderId;
    private String orderNo;
    private Long userId;
    private String nickname;
    private String scriptName;
    private Integer playerCount;
    private Long sessionId;
    private String sessionNo;
    private LocalDateTime sessionStartTime;
    private LocalDateTime checkedInAt;
    /** 同场次已核销人数 / 总人数，便于店员判断还有谁没到 */
    private Integer sessionCheckedCount;
    private Integer sessionPlayerCount;
}
