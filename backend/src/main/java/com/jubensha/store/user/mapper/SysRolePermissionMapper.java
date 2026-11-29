package com.jubensha.store.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jubensha.store.user.entity.SysRolePermission;
import org.apache.ibatis.annotations.Mapper;

/**
 * 角色权限关联 Mapper。单表 CRUD 由 MyBatis-Plus 提供，复杂聚合在 Service 层用 QueryWrapper 组装。
 */
@Mapper
public interface SysRolePermissionMapper extends BaseMapper<SysRolePermission> {
}
