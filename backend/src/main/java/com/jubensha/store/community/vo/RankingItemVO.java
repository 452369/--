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
 * 榜单条目
 */
@Data
public class RankingItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer rank;
    private Long id;
    private String name;
    private String cover;
    private String avatar;
    private String subtitle;
    private BigDecimal score;
    private Integer heat;
    private Integer salesCount;
    private Integer playerCount;
    private BigDecimal revenue;
    private String extra;
}
