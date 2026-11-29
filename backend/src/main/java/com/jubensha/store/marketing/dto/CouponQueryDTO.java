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
 * 优惠券分页查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CouponQueryDTO extends PageQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    private String keyword;
    private Integer status;
    private String couponType;
}
