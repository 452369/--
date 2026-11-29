package com.jubensha.store.group.vo;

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
 * 可预约时段
 */
@Data
public class SlotVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long timeSlotId;
    private String code;
    private String name;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Boolean available;
    /** 不可用原因，如：该时段已排满 / 已有拼局 */
    private String reason;
    private Integer remainSeats;
    private Long occupiedGroupId;
}
