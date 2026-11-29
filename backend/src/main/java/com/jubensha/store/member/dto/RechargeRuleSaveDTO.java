package com.jubensha.store.member.dto;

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
 * 储值规则保存入参
 */
@Data
public class RechargeRuleSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    @NotBlank(message = "请输入规则名称")
    private String name;
    @NotNull(message = "请输入充值金额") @DecimalMin(value = "1.00", message = "充值金额至少 1 元")
    private BigDecimal rechargeAmount;
    private BigDecimal giftAmount;
    private Integer giftPoints;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private Integer status;
    private Integer sort;
}
