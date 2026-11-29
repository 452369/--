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
 * 结算试算入参（不落库）
 */
@Data
public class OrderPreviewDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "请选择剧本")
    private Long scriptId;
    private Long groupId;
    @NotNull(message = "请填写人数") @Min(value = 1, message = "人数至少 1 人")
    private Integer playerCount;
    private Long memberCouponId;
    private Integer pointsUsed;
}
