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
 * 拼局详情
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class GroupDetailVO extends GroupVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long sessionId;
    private Long orderId;
    private String cancelReason;
    private LocalDateTime formedAt;
    private LocalDateTime lockedAt;
    /** 当前用户对应的订单 ID（用于直接跳转支付） */
    private Long myOrderId;
    /** 当前用户是否正在申请退款（已让出名额，审核中不可再次加入） */
    private Boolean refunding;
}
