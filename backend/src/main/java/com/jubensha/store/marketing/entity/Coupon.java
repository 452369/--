package com.jubensha.store.marketing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.jubensha.store.common.entity.BaseEntity;
import com.jubensha.store.marketing.enums.CouponScopeType;
import com.jubensha.store.marketing.enums.CouponType;
import com.jubensha.store.marketing.enums.CouponValidType;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 优惠券模板。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mk_coupon")
public class Coupon extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private CouponType couponType;

    private BigDecimal faceValue;
    private BigDecimal discountRate;
    /** 使用门槛（订单实付金额） */
    private BigDecimal thresholdAmount;
    /** 折扣券最高优惠上限 */
    private BigDecimal maxDiscount;

    /** 发行总量，-1 表示不限 */
    private Integer totalCount;
    private Integer issuedCount;
    private Integer perUserLimit;

    private CouponValidType validType;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private Integer validDays;

    private CouponScopeType scopeType;
    /** 适用范围 ID，逗号分隔 */
    private String scopeIds;

    /** 是否可与会员等级折扣叠加 */
    private Integer stackable;

    private String description;
    private Integer status;

    @Version
    private Integer version;
}
