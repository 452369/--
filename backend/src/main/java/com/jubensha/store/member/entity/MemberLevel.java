package com.jubensha.store.member.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jubensha.store.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 会员等级（折扣体系与积分倍率的唯一来源）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mm_member_level")
public class MemberLevel extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;
    private String name;
    private Integer levelOrder;

    /** 折扣率，1.00 表示不打折，0.95 表示 95 折 */
    private BigDecimal discountRate;

    /** 升级所需累计消费 */
    private BigDecimal upgradeAmount;

    /** 积分倍率 */
    private BigDecimal pointsRate;

    private String icon;
    private String benefits;
}
