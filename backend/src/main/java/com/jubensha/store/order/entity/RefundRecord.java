package com.jubensha.store.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jubensha.store.common.entity.BaseEntity;
import com.jubensha.store.order.enums.PayChannel;
import com.jubensha.store.order.enums.PaymentStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款记录。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("od_refund_record")
public class RefundRecord extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String refundNo;
    private Long orderId;
    private Long paymentId;
    private BigDecimal amount;
    /** 违约金/手续费 */
    private BigDecimal fee;
    private String reason;
    private PaymentStatus status;
    private PayChannel channel;
    private Long operatorId;
    private LocalDateTime refundedAt;
}
