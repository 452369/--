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
 * 剧本上下架入参
 */
@Data
public class ScriptStatusDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "请选择目标状态")
    private String status;
    private String reason;
}
