package com.jubensha.store.statistics.vo;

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
 * 复购率分析
 */
@Data
public class RepeatVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String period;
    private Integer consumeMembers;
    private Integer repeatMembers;
    private BigDecimal repeatRate;
    private Integer newMembers;
    private BigDecimal avgOrderAmount;
    private BigDecimal avgConsumePerMember;
}
