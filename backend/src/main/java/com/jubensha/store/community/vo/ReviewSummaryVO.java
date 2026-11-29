package com.jubensha.store.community.vo;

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
 * 剧本评分汇总
 */
@Data
public class ReviewSummaryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long scriptId;
    private BigDecimal avgScore;
    private BigDecimal dmAvgScore;
    private Long totalCount;
    /** 1-5 星各自数量 */
    private Map<Integer, Long> distribution;
    private BigDecimal goodRate;
}
