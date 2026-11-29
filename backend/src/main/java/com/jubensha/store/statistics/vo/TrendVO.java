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
 * 趋势数据点
 */
@Data
public class TrendVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** X 轴：日期或时间段 */
    private String date;
    private String label;
    private BigDecimal value;
    private BigDecimal secondaryValue;
}
