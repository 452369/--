package com.jubensha.store.script.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jubensha.store.common.entity.BaseEntity;
import com.jubensha.store.script.enums.ScriptRecordType;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 剧本状态变更 / 损坏维修记录。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sc_script_status_record")
public class ScriptStatusRecord extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long scriptId;

    private ScriptRecordType recordType;

    private String beforeStatus;
    private String afterStatus;

    /** 损坏等级 1 轻微 2 中等 3 报废 */
    private Integer damageLevel;

    private Integer quantity;

    /** 维修费用 */
    private BigDecimal cost;

    private String description;
    /** 现场照片，逗号分隔 */
    private String images;

    /** 登记人 */
    private Long handlerId;
}
