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
 * 上座率数据
 */
@Data
public class OccupancyVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;
    private String type;
    private Integer seatTotal;
    private Integer seatSold;
    private BigDecimal rate;
    private Integer sessionCount;
}
