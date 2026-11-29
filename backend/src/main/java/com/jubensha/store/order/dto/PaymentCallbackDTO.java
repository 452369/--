package com.jubensha.store.order.dto;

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
import com.jubensha.store.common.result.PageQuery;

/**
 * 支付回调入参（模拟第三方）
 */
@Data
public class PaymentCallbackDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "缺少订单号")
    private String orderNo;
    @NotBlank(message = "缺少幂等键")
    private String idempotentKey;
    private String thirdPartyNo;
    private BigDecimal amount;
    private String channel;
    /** 回调状态 SUCCESS/FAIL */
    private String status;
    /** 签名，用于校验回调合法性 */
    private String sign;
}
