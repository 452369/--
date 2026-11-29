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
 * 退款流水
 */
@Data
public class RefundVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String refundNo;
    private BigDecimal amount;
    private BigDecimal fee;
    private String reason;
    private String status;
    private String channel;
    private LocalDateTime refundedAt;
}
