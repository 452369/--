package com.jubensha.store.group.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.jubensha.store.common.entity.BaseEntity;
import com.jubensha.store.group.enums.GroupStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 拼局（招募单元）。
 * <p>满足成团条件后由 GroupServiceImpl 自动生成场次（履约单元）并回写 sessionId。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gp_group")
public class ScriptGroup extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String groupNo;

    private Long scriptId;

    /** 发起人用户 ID */
    private Long initiatorId;

    private LocalDate groupDate;

    private Long timeSlotId;

    private LocalDateTime startTime;
    private LocalDateTime endTime;

    private Long roomId;

    /** 目标人数（剧本建议人数上限） */
    private Integer needPlayers;
    /** 最低成团人数（按配置比例计算） */
    private Integer minPlayers;

    private Integer currentPlayers;

    /** 已支付人数：名额锁定与成团判定以支付为准 */
    private Integer paidPlayers;

    /** 下单时的单价快照，避免剧本改价影响历史订单 */
    private BigDecimal pricePerPerson;

    private GroupStatus status;

    /** 到期未成团是否转整车预约 */
    private Integer autoFullCar;

    private LocalDateTime deadlineAt;
    private LocalDateTime formedAt;
    private LocalDateTime lockedAt;
    private LocalDateTime cancelledAt;
    private String cancelReason;

    /** 成局后生成的场次 */
    private Long sessionId;
    /** 关联订单（整车/主订单） */
    private Long orderId;

    private String remark;

    @Version
    private Integer version;
}
