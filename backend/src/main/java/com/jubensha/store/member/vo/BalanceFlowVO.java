package com.jubensha.store.member.vo;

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
 * 储值流水
 */
@Data
public class BalanceFlowVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String flowNo;
    private String flowType;
    private String flowTypeLabel;
    private BigDecimal amount;
    private BigDecimal giftAmount;
    private BigDecimal beforeBalance;
    private BigDecimal afterBalance;
    private String bizType;
    private Long bizId;
    private String remark;
    private LocalDateTime createdAt;
}
