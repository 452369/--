package com.jubensha.store.member.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jubensha.store.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 储值赠额规则（可配置）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mm_recharge_rule")
public class RechargeRule extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private BigDecimal rechargeAmount;
    private BigDecimal giftAmount;
    private Integer giftPoints;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private Integer status;
    private Integer sort;
}
