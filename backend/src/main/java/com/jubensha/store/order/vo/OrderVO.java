package com.jubensha.store.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.Map;

/**
 * 订单列表项
 */
@Data
public class OrderVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String orderNo;
    private String orderType;
    private String orderTypeLabel;
    private Long scriptId;
    private String scriptName;
    private String scriptCover;
    private Long groupId;
    private Long sessionId;
    private String contactName;
    private String contactPhone;
    private Integer playerCount;
    private BigDecimal unitPrice;
    private BigDecimal totalAmount;
    private BigDecimal promotionAmount;
    private BigDecimal payAmount;
    private BigDecimal paidAmount;
    private BigDecimal refundAmount;
    private String status;
    private String statusLabel;
    private String payType;
    private String payTypeLabel;
    private LocalDateTime payTime;
    private LocalDateTime expireAt;
    private LocalDateTime sessionStartTime;
    /** 核销码（支付成功后生成，未支付为空） */
    private String checkinCode;
    /** 核销时间，为空表示未核销 */
    private LocalDateTime checkedInAt;
    private LocalDateTime createdAt;
    /** 待支付剩余秒数 */
    private Long remainSeconds;
    private Boolean canPay;
    private Boolean canCancel;
    private Boolean canRefund;
    private Boolean canReview;
}
