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
 * 支付记录。
 * <p>idempotent_key 具有数据库唯一约束，是支付回调幂等的最终保障。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("od_payment_record")
public class PaymentRecord extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String paymentNo;
    private Long orderId;
    private String orderNo;
    private PayChannel channel;
    private BigDecimal amount;
    private PaymentStatus status;

    /** 幂等键：支付渠道回调号或系统生成的请求号 */
    private String idempotentKey;
    private String thirdPartyNo;
    private String callbackBody;
    private LocalDateTime callbackAt;
    private String failReason;
}
