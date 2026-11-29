package com.jubensha.store.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jubensha.store.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_role")
public class SysRole extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 角色编码 ADMIN/MANAGER/STAFF/DM/PLAYER */
    private String code;

    private String name;
    private String description;

    /** 数据范围 1 本人 2 本门店 3 全部 */
    private Integer dataScope;

    private Integer sort;
    private Integer status;
}
