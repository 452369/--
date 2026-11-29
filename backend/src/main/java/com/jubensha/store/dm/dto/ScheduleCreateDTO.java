package com.jubensha.store.dm.dto;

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
 * 排班新增入参
 */
@Data
public class ScheduleCreateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "请选择 DM")
    private Long dmId;
    @NotNull(message = "请选择排班日期")
    private LocalDate scheduleDate;
    @NotNull(message = "请选择时段")
    private Long timeSlotId;
    private String status;
    private String remark;
}
