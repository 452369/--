package com.jubensha.store.system.dto;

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
 * 系统配置保存入参
 */
@Data
public class ConfigSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotEmpty(message = "配置项不能为空")
    private List<ConfigItemDTO> items;
}
