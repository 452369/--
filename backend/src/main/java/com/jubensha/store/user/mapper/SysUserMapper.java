package com.jubensha.store.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jubensha.store.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Set;

/**
 * 用户 Mapper。
 * <p>RBAC 的角色/权限查询使用注解 SQL，避免为两条简单关联查询引入 XML。</p>
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 查询用户拥有的角色编码集合。
     */
    @Select("""
            SELECT r.code
            FROM sys_user_role ur
            JOIN sys_role r ON r.id = ur.role_id AND r.deleted = 0
            WHERE ur.user_id = #{userId} AND r.status = 1
            """)
    Set<String> selectRoleCodes(@Param("userId") Long userId);

    /**
     * 查询用户拥有的权限标识集合（经角色间接获得）。
     */
    @Select("""
            SELECT DISTINCT p.code
            FROM sys_user_role ur
            JOIN sys_role r ON r.id = ur.role_id AND r.deleted = 0 AND r.status = 1
            JOIN sys_role_permission rp ON rp.role_id = r.id
            JOIN sys_permission p ON p.id = rp.permission_id AND p.deleted = 0
            WHERE ur.user_id = #{userId}
            """)
    Set<String> selectPermissionCodes(@Param("userId") Long userId);

    /**
     * 查询用户的角色 ID 集合（角色分配回显）。
     */
    @Select("SELECT role_id FROM sys_user_role WHERE user_id = #{userId}")
    Set<Long> selectRoleIds(@Param("userId") Long userId);
}
