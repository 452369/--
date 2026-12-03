package com.jubensha.store.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jubensha.store.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款申请单：用户申请 -> 门店审核 -> 通过后执行退款。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("od_refund_request")
public class RefundRequest extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;
    private Long userId;
    private Long scriptId;
    private String orderNo;

    /** 退款原因 */
    private String reason;
    /** 申请时预估实退金额 */
    private BigDecimal amount;
    /** 申请时预估违约金 */
    private BigDecimal fee;

    /** PENDING / APPROVED / REJECTED / CANCELLED */
    private String status;
    private Long reviewBy;
    private LocalDateTime reviewAt;
    private String reviewNote;
}
