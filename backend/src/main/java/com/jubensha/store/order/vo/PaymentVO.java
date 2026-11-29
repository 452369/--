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
 * 支付流水
 */
@Data
public class PaymentVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String paymentNo;
    private String channel;
    private String channelLabel;
    private BigDecimal amount;
    private String status;
    private String statusLabel;
    private String thirdPartyNo;
    private LocalDateTime callbackAt;
    private LocalDateTime createdAt;
}
