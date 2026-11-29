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
 * 储值入参
 */
@Data
public class RechargeDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 储值规则 ID，与 amount 二选一 */
    private Long ruleId;
    private BigDecimal amount;
    private String payType;
    private String remark;
}
