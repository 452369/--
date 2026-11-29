package com.jubensha.store.session.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jubensha.store.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalTime;

/**
 * 营业时段（下午场 / 晚场 / 午夜场）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("op_time_slot")
public class TimeSlot extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;
    private String name;
    private LocalTime startTime;
    private LocalTime endTime;
    /** 是否跨天（午夜场） */
    private Integer crossDay;
    private Integer sort;
    private Integer status;
}
