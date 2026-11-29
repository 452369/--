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
 * 订单玩家明细入参
 */
@Data
public class OrderPlayerDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "请填写玩家姓名")
    private String playerName;
    private String phone;
    private String seatNo;
    private Boolean leader;
}
