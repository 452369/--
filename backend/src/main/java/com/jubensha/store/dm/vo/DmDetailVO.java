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
 * DM 详情
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DmDetailVO extends DmVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<ScheduleVO> upcomingSchedules;
    private Long recentSessionCount;
}
