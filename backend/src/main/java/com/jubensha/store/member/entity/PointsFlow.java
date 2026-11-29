package com.jubensha.store.member.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jubensha.store.member.enums.PointsFlowType;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 积分流水。
 */
@Data
@TableName("mm_points_flow")
public class PointsFlow implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long memberId;
    private String flowNo;
    private PointsFlowType flowType;

    /** 积分变动（正增负减） */
    private Integer points;

    private Integer beforePoints;
    private Integer afterPoints;

    private String bizType;
    private Long bizId;
    private String remark;
    private Long operatorId;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    @TableField("deleted")
    private Integer deleted;
}
