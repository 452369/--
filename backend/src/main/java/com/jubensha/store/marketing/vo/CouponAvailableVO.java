package com.jubensha.store.marketing.vo;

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
 * 订单可用券试算结果
 */
@Data
public class CouponAvailableVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long memberCouponId;
    private Long couponId;
    private String name;
    private String couponType;
    private BigDecimal discountAmount;
    private Boolean usable;
    private String reason;
}
