package com.jubensha.store.member.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jubensha.store.member.enums.BalanceFlowType;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 储值流水。不可变记录，故不继承 BaseEntity（无需 created_by/updated_by 之外的审计列）。
 */
@Data
@TableName("mm_balance_flow")
public class BalanceFlow implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long memberId;
    private String flowNo;
    private BalanceFlowType flowType;

    /** 本金变动（正增负减） */
    private BigDecimal amount;
    /** 赠送金变动 */
    private BigDecimal giftAmount;

    private BigDecimal beforeBalance;
    private BigDecimal afterBalance;

    private String bizType;
    private Long bizId;
    private String remark;
    private Long operatorId;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    @TableField("deleted")
    private Integer deleted;
}
