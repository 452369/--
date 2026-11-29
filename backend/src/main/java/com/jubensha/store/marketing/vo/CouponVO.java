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
 * 优惠券模板
 */
@Data
public class CouponVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String name;
    private String couponType;
    private String couponTypeLabel;
    private BigDecimal faceValue;
    private BigDecimal discountRate;
    private BigDecimal thresholdAmount;
    private BigDecimal maxDiscount;
    private Integer totalCount;
    private Integer issuedCount;
    private Integer usedCount;
    private Integer perUserLimit;
    private String validType;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private Integer validDays;
    private String scopeType;
    private String scopeTypeLabel;
    private List<String> scopeIds;
    private String scopeDesc;
    private Integer stackable;
    private String description;
    private Integer status;
    private LocalDateTime createdAt;
}
