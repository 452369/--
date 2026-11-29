package com.jubensha.store.statistics.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 每日经营统计快照。
 */
@Data
@TableName("st_daily_stat")
public class DailyStat implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private LocalDate statDate;

    private Integer sessionCount;
    private Integer finishedCount;
    private Integer seatTotal;
    private Integer seatSold;
    private BigDecimal occupancyRate;

    private Integer orderCount;
    private Integer paidOrderCount;
    private BigDecimal revenue;
    private BigDecimal refundAmount;

    private Integer newMemberCount;
    private Integer consumeMembers;
    private Integer repeatMembers;
    private BigDecimal repeatRate;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
