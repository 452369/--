package com.jubensha.store.dm.vo;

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
 * DM 绩效
 */
@Data
public class DmPerformanceVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer rank;
    private Long dmId;
    private String stageName;
    private String avatar;
    private String level;
    private String levelLabel;
    private Integer sessionCount;
    private Integer playerCount;
    private BigDecimal avgRating;
    private BigDecimal goodRate;
    private BigDecimal revenue;
    private BigDecimal loadRate;
}
