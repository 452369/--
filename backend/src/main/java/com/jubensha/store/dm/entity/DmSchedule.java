package com.jubensha.store.dm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.jubensha.store.common.entity.BaseEntity;
import com.jubensha.store.dm.enums.ScheduleStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DM 排班。
 * <p>唯一约束 (dm_id, schedule_date, time_slot_id, deleted) 提供数据库级兜底，
 * 冲突检测使用「时间区间重叠 + 休息间隔」算法，支持跨天午夜场。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("dm_schedule")
public class DmSchedule extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long dmId;

    private LocalDate scheduleDate;
    private Long timeSlotId;

    /** 实际开始时间（含日期），已包含休息间隔 */
    private LocalDateTime startTime;
    /** 实际结束时间（含日期） */
    private LocalDateTime endTime;

    private ScheduleStatus status;

    private Long sessionId;

    /** AUTO 自动匹配 / MANUAL 手动排班 */
    private String source;
    private String remark;

    @Version
    private Integer version;
}
