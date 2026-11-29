package com.jubensha.store.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jubensha.store.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 权限（目录 / 菜单 / 按钮与接口）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_permission")
public class SysPermission extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long parentId;

    /** 权限标识，如 script:create */
    private String code;

    private String name;

    /** 1 目录 2 菜单 3 按钮/接口 */
    private Integer type;

    private String module;
    private String path;
    private String icon;
    private Integer sort;
}
