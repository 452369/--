package com.jubensha.store.order.dto;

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
 * 创建订单入参
 */
@Data
public class OrderCreateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "请选择剧本")
    private Long scriptId;
    /** GROUP 拼局 / FULL_CAR 整车 / WALK_IN 散客 */
    private String orderType;
    private Long groupId;
    private Long sessionId;
    @NotNull(message = "请填写人数") @Min(value = 1, message = "人数至少 1 人")
    private Integer playerCount;
    @NotBlank(message = "请填写联系人")
    private String contactName;
    @NotBlank(message = "请填写联系电话") @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String contactPhone;
    /** 使用的会员券 ID */
    private Long memberCouponId;
    /** 使用积分 */
    private Integer pointsUsed;
    private List<OrderPlayerDTO> players;
    @Size(max = 200, message = "备注最长 200 字")
    private String remark;

    /**
     * 内部标记：整车补单（发起人为剩余名额买单）时剩余人数可能小于剧本最少人数，
     * 此时跳过 playerCount 下限校验。仅服务端内部调用设置，前端传入一律忽略。
     */
    @com.fasterxml.jackson.annotation.JsonIgnore
    private boolean skipPlayerCountCheck;
}
