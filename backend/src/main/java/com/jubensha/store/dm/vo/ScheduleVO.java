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
 * 排班记录
 */
@Data
public class ScheduleVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long dmId;
    private String dmStageName;
    private LocalDate scheduleDate;
    private Long timeSlotId;
    private String timeSlotName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String status;
    private String statusLabel;
    private Long sessionId;
    private String sessionNo;
    private String scriptName;
    private String source;
    private String remark;
}
