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
 * 订单详情
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrderDetailVO extends OrderVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private BigDecimal levelDiscount;
    private BigDecimal couponAmount;
    private BigDecimal pointsDeduct;
    private Integer pointsUsed;
    private Integer pointsEarned;
    private String couponName;
    private String remark;
    private String cancelReason;
    private LocalDateTime cancelledAt;
    private LocalDateTime finishedAt;
    private List<OrderPlayerVO> players;
    private List<PaymentVO> payments;
    private List<RefundVO> refunds;
}
