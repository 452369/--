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
 * 剧本新增/编辑入参
 */
@Data
public class ScriptSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    @NotBlank(message = "请输入剧本编号")
    private String code;
    @NotBlank(message = "请输入剧本名称")
    private String name;
    @NotBlank(message = "请选择剧本题材")
    private String category;
    @NotNull(message = "请填写难度") @Min(value = 1, message = "难度最小为 1") @Max(value = 5, message = "难度最大为 5")
    private Integer difficulty;
    @NotNull(message = "请填写最少人数") @Min(value = 1, message = "最少人数至少为 1")
    private Integer minPlayers;
    @NotNull(message = "请填写最多人数")
    private Integer maxPlayers;
    @NotNull(message = "请填写时长（分钟）") @Min(value = 30, message = "时长至少 30 分钟")
    private Integer durationMinutes;
    @NotNull(message = "请填写单人价格")
    private BigDecimal price;
    private BigDecimal originalPrice;
    private String cover;
    private List<String> images;
    private List<String> tags;
    private String author;
    private String publisher;
    private String intro;
    private String background;
    private Integer stock;
    private Integer recommended;
    private String status;
}
