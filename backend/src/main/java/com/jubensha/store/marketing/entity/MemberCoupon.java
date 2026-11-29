package com.jubensha.store.marketing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.jubensha.store.common.entity.BaseEntity;
import com.jubensha.store.marketing.enums.MemberCouponSource;
import com.jubensha.store.marketing.enums.MemberCouponStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 会员持有的优惠券（券实例）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mk_member_coupon")
public class MemberCoupon extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long couponId;
    private Long userId;
    private Long memberId;
    private String couponNo;

    private MemberCouponStatus status;
    private MemberCouponSource source;

    private LocalDateTime receivedAt;
    /** 失效时间（发放时按模板快照，避免模板改动影响已发券） */
    private LocalDateTime expireAt;
    private LocalDateTime usedAt;
    private Long orderId;

    @Version
    private Integer version;
}
