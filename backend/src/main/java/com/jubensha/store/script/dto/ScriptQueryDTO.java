package com.jubensha.store.script.dto;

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
import com.jubensha.store.common.result.PageQuery;

/**
 * 剧本分页查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ScriptQueryDTO extends PageQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    private String keyword;
    private String category;
    private String status;
    private Integer difficulty;
    private Integer minPlayers;
    /**
     * 可玩人数：玩家「能凑出的总人数」，命中 min_players &lt;= N &lt;= max_players 的剧本。
     * 与 minPlayers（剧本最少人数下限）语义不同，玩家端筛选用这个。
     */
    private Integer players;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Integer recommended;
    /** 是否只查询可预约剧本（玩家端默认 true） */
    private Boolean bookable;
}
