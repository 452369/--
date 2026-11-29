package com.jubensha.store.session.vo;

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
 * 场次列表项
 */
@Data
public class SessionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String sessionNo;
    private Long scriptId;
    private String scriptName;
    private String scriptCover;
    private String category;
    private String categoryLabel;
    private Long groupId;
    private Long roomId;
    private String roomName;
    private Long dmId;
    private String dmName;
    private String dmAvatar;
    private LocalDate sessionDate;
    private Long timeSlotId;
    private String timeSlotName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer seatTotal;
    private Integer seatSold;
    /** 上座率（%）= 已售座位 / 总座位 */
    private BigDecimal occupancyRate;
    private String status;
    private String statusLabel;
    private BigDecimal revenueAmount;
    private LocalDateTime checkedInAt;
    private LocalDateTime finishedAt;
    private String remark;
}
