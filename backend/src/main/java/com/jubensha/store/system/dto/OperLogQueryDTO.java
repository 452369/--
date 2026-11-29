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
 * 操作日志分页查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OperLogQueryDTO extends PageQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    private String module;
    private String username;
    private String keyword;
    private Boolean success;
    private LocalDate startDate;
    private LocalDate endDate;
}
