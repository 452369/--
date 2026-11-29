package com.jubensha.store.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jubensha.store.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 订单玩家明细（座位名单）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("od_order_player")
public class OrderPlayer extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    /** 平台用户 ID，散客可为空 */
    private Long userId;
    private String playerName;
    private String phone;
    private String seatNo;
    private Integer isLeader;
}
