package com.jubensha.store.script.vo;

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
 * 剧本列表项
 */
@Data
public class ScriptVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String code;
    private String name;
    private String category;
    private String categoryLabel;
    private Integer difficulty;
    private Integer minPlayers;
    private Integer maxPlayers;
    private Integer durationMinutes;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private String cover;
    private List<String> tags;
    private String status;
    private String statusLabel;
    private Integer stock;
    private Integer heat;
    private BigDecimal rating;
    private Integer ratingCount;
    private Integer salesCount;
    private Integer playerCount;
    private Integer recommended;
    private String publisher;
}
