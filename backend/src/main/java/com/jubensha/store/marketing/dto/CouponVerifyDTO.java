package com.jubensha.store.marketing.dto;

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
 * 优惠券核销入参
 */
@Data
public class CouponVerifyDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "请输入券码")
    private String couponNo;
    private Long orderId;
}
