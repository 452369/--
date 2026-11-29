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
 * DM 列表项
 */
@Data
public class DmVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long userId;
    private String dmNo;
    private String stageName;
    private String avatar;
    private String phone;
    private Integer gender;
    private String level;
    private String levelLabel;
    private List<String> goodGenres;
    private List<String> goodGenreLabels;
    private String intro;
    private BigDecimal sessionPrice;
    private BigDecimal rating;
    private Integer ratingCount;
    private Integer totalSessions;
    private Integer totalPlayers;
    private BigDecimal goodRate;
    private Integer restMinutes;
    private String workStatus;
    private String workStatusLabel;
    private LocalDate entryDate;
}
