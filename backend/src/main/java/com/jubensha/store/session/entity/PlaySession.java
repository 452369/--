package com.jubensha.store.session.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.jubensha.store.common.entity.BaseEntity;
import com.jubensha.store.session.enums.SessionStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 场次（履约单元）。由拼局成团、整车预约或散客开台生成。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("op_session")
public class PlaySession extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String sessionNo;
    private Long scriptId;
    private Long groupId;
    private Long roomId;

    /** 关联 DM */
    private Long dmId;

    private LocalDate sessionDate;
    private Long timeSlotId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    /** 总座位 */
    private Integer seatTotal;
    /** 已售座位 */
    private Integer seatSold;

    private SessionStatus status;

    /** 本场营业额（实付合计） */
    private BigDecimal revenueAmount;

    private LocalDateTime checkedInAt;
    private LocalDateTime finishedAt;
    private String remark;

    @Version
    private Integer version;
}
