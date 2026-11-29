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
 * 我的券
 */
@Data
public class MemberCouponVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long couponId;
    private String couponNo;
    private String name;
    private String couponType;
    private String couponTypeLabel;
    private BigDecimal faceValue;
    private BigDecimal discountRate;
    private BigDecimal thresholdAmount;
    private BigDecimal maxDiscount;
    private String status;
    private String statusLabel;
    private LocalDateTime receivedAt;
    private LocalDateTime expireAt;
    private LocalDateTime usedAt;
    private String scopeType;
    private List<String> scopeIds;
    private String scopeDesc;
    private Integer stackable;
    private String description;
    /** 是否在有效期内且未使用 */
    private Boolean usable;
    /** 不可用原因 */
    private String unusableReason;
}
