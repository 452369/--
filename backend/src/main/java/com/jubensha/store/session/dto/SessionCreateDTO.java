package com.jubensha.store.session.dto;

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
 * 散客开台/手动建场次入参
 */
@Data
public class SessionCreateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "请选择剧本")
    private Long scriptId;
    @NotNull(message = "请选择日期")
    private LocalDate sessionDate;
    @NotNull(message = "请选择时段")
    private Long timeSlotId;
    private Long roomId;
    private Long dmId;
    @NotNull(message = "请填写人数") @Min(value = 1, message = "人数至少 1 人")
    private Integer playerCount;
    @NotBlank(message = "请填写联系人")
    private String contactName;
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String contactPhone;
    private String remark;
}
