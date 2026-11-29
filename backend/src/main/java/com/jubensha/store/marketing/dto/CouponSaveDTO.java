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
 * 优惠券模板保存入参
 */
@Data
public class CouponSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    @NotBlank(message = "请输入券名称")
    private String name;
    @NotBlank(message = "请选择券类型")
    private String couponType;
    private BigDecimal faceValue;
    private BigDecimal discountRate;
    private BigDecimal thresholdAmount;
    private BigDecimal maxDiscount;
    private Integer totalCount;
    private Integer perUserLimit;
    @NotBlank(message = "请选择有效期类型")
    private String validType;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private Integer validDays;
    private String scopeType;
    /** 适用范围 ID 集合：指定剧本或指定题材 */
    private List<String> scopeIds;
    private Integer stackable;
    private String description;
    private Integer status;
}
