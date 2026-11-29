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
 * 退款入参
 */
@Data
public class RefundDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private BigDecimal amount;
    @NotBlank(message = "请填写退款原因")
    private String reason;
}
