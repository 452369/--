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
 * 热销剧本
 */
@Data
public class HotScriptVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long scriptId;
    private String name;
    private String category;
    private String categoryLabel;
    private String cover;
    private Integer salesCount;
    private Integer playerCount;
    private BigDecimal revenue;
    private BigDecimal rating;
    private BigDecimal occupancyRate;
}
