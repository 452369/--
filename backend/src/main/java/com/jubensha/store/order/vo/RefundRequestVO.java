package com.jubensha.store.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款申请 VO（玩家端看自己的、管理端看全部）。
 */
@Data
public class RefundRequestVO implements Serializable {

    private Long id;
    private Long orderId;
    private String orderNo;
    private Long userId;
    private String userNickname;
    private Long scriptId;
    private String scriptName;
    private String reason;
    /** 预估实退金额 */
    private BigDecimal amount;
    /** 预估违约金 */
    private BigDecimal fee;
    /** PENDING / APPROVED / REJECTED / CANCELLED */
    private String status;
    private String statusLabel;
    private String reviewNote;
    private LocalDateTime reviewAt;
    private LocalDateTime createdAt;
    /** 预计处理时限（小时），取自 sys_config.refund.review.hours */
    private Integer reviewHours;
    /** 预计完成时间 = createdAt + reviewHours */
    private LocalDateTime expectedAt;
}
