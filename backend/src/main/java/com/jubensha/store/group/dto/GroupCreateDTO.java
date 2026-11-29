package com.jubensha.store.group.dto;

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
 * 发起拼局入参
 */
@Data
public class GroupCreateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "请选择剧本")
    private Long scriptId;
    @NotNull(message = "请选择开局日期") @FutureOrPresent(message = "开局日期不能早于今天")
    private LocalDate groupDate;
    @NotNull(message = "请选择时段")
    private Long timeSlotId;
    /** 目标人数，必须在剧本 min/max 之间 */
    @NotNull(message = "请填写人数") @Min(value = 1, message = "人数至少 1 人")
    private Integer players;
    private Long roomId;
    private Boolean autoFullCar;
    @Size(max = 200, message = "备注最长 200 字")
    private String remark;
}
