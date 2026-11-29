package com.jubensha.store.community.dto;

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
 * 发布评价入参
 */
@Data
public class ReviewCreateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "请选择已完成订单")
    private Long orderId;
    @NotNull(message = "请给出剧本评分") @Min(value = 1, message = "评分最低 1 星") @Max(value = 5, message = "评分最高 5 星")
    private Integer score;
    @Min(value = 1, message = "评分最低 1 星") @Max(value = 5, message = "评分最高 5 星")
    private Integer dmScore;
    @NotBlank(message = "请写下你的剧评") @Size(min = 5, max = 2000, message = "剧评长度需在 5-2000 字之间")
    private String content;
    private Boolean isSpoiler;
    private List<String> images;
}
