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
 * 优惠券发放入参
 */
@Data
public class CouponIssueDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotEmpty(message = "请选择发放对象")
    private List<Long> userIds;
    private String remark;
}
