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
 * 经营概览
 */
@Data
public class OverviewVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private BigDecimal todayRevenue;
    private Integer todaySessions;
    private BigDecimal todayOccupancy;
    private Integer todayNewMembers;
    private Integer todayOrders;
    private BigDecimal yesterdayRevenue;
    private BigDecimal revenueGrowth;
    private BigDecimal weekRevenue;
    private BigDecimal monthRevenue;
    private Integer monthOrders;
    private Long totalMembers;
    private Long totalScripts;
    private BigDecimal monthRepeatRate;
    private LocalDate statDate;
}
