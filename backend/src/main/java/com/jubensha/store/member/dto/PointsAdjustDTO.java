package com.jubensha.store.member.dto;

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
 * 积分调整入参
 */
@Data
public class PointsAdjustDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "请填写积分变动值（正增负减）")
    private Integer points;
    @NotBlank(message = "请选择调整类型")
    private String type;
    @NotBlank(message = "请填写调整原因")
    private String remark;
}
