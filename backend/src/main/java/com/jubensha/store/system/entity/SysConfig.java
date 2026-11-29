package com.jubensha.store.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jubensha.store.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统配置（业务规则可配置项，避免规则硬编码）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_config")
public class SysConfig extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String configKey;
    private String configValue;
    private String configName;
    private String configGroup;
    /** STRING / INT / BOOL / DECIMAL / JSON */
    private String valueType;
    /** 是否允许在管理端修改 */
    private Integer editable;
    private String remark;
}
