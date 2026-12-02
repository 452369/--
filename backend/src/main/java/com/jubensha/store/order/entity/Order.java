package com.jubensha.store.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.jubensha.store.common.entity.BaseEntity;
import com.jubensha.store.order.enums.OrderStatus;
import com.jubensha.store.order.enums.OrderType;
import com.jubensha.store.order.enums.PayChannel;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单。
 *
 * <p>金额字段说明（金额口径集中在此，便于 README 与统计口径对齐）：</p>
 * <ul>
 *   <li>totalAmount：单价快照 × 人数，原价</li>
 *   <li>levelDiscount：会员等级折扣优惠</li>
 *   <li>couponAmount：优惠券优惠</li>
 *   <li>pointsDeduct：积分抵扣金额</li>
 *   <li>promotionAmount：优惠合计 = levelDiscount + couponAmount + pointsDeduct</li>
 *   <li>payAmount：应付 = totalAmount - promotionAmount（不低于 0.01）</li>
 *   <li>paidAmount：实付；refundAmount：已退款</li>
 * </ul>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("od_order")
public class Order extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;
    private Long userId;
    private Long memberId;

    private OrderType orderType;

    private Long groupId;
    private Long scriptId;
    private Long sessionId;

    private String contactName;
    private String contactPhone;

    private Integer playerCount;
    private BigDecimal unitPrice;
    private BigDecimal totalAmount;
    private BigDecimal levelDiscount;
    private BigDecimal couponAmount;
    private BigDecimal pointsDeduct;
    private BigDecimal promotionAmount;
    private BigDecimal payAmount;
    private BigDecimal paidAmount;
    private BigDecimal refundAmount;

    /** 使用的会员券 ID */
    private Long memberCouponId;
    private Integer pointsUsed;
    private Integer pointsEarned;

    private OrderStatus status;
    private PayChannel payType;
    private LocalDateTime payTime;

    /** 核销码：支付成功后生成，玩家凭码/二维码入场 */
    private String checkinCode;
    private LocalDateTime checkedInAt;
    private Long checkedInBy;

    /** 支付超时时间，由系统配置 order.pay.timeout.minutes 计算 */
    private LocalDateTime expireAt;

    /** 场次开始时间快照，用于退款时间窗判定 */
    private LocalDateTime sessionStartTime;

    private String cancelReason;
    private LocalDateTime cancelledAt;
    private LocalDateTime finishedAt;
    private String remark;

    @Version
    private Integer version;
}
