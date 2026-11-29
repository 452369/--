package com.jubensha.store.user.service.impl;

import com.jubensha.store.user.service.RoleService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.user.dto.RoleSaveDTO;
import com.jubensha.store.user.entity.SysPermission;
import com.jubensha.store.user.entity.SysRole;
import com.jubensha.store.user.entity.SysRolePermission;
import com.jubensha.store.user.entity.SysUserRole;
import com.jubensha.store.user.mapper.SysPermissionMapper;
import com.jubensha.store.user.mapper.SysRoleMapper;
import com.jubensha.store.user.mapper.SysRolePermissionMapper;
import com.jubensha.store.user.mapper.SysUserRoleMapper;
import com.jubensha.store.user.vo.PermissionVO;
import com.jubensha.store.user.vo.RoleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 角色与权限服务。
 */
@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

    private final SysRoleMapper sysRoleMapper;
    private final SysPermissionMapper sysPermissionMapper;
    private final SysRolePermissionMapper sysRolePermissionMapper;
    private final SysUserRoleMapper sysUserRoleMapper;

    public List<RoleVO> list() {
        List<SysRole> roles = sysRoleMapper.selectList(Wrappers.<SysRole>lambdaQuery()
                .orderByAsc(SysRole::getSort, SysRole::getId));
        return roles.stream().map(role -> {
            RoleVO vo = new RoleVO();
            vo.setId(role.getId());
            vo.setCode(role.getCode());
            vo.setName(role.getName());
            vo.setDescription(role.getDescription());
            vo.setDataScope(role.getDataScope());
            vo.setSort(role.getSort());
            vo.setStatus(role.getStatus());
            vo.setCreatedAt(role.getCreatedAt());
            vo.setPermissionIds(sysRolePermissionMapper.selectList(Wrappers.<SysRolePermission>lambdaQuery()
                            .eq(SysRolePermission::getRoleId, role.getId())).stream()
                    .map(SysRolePermission::getPermissionId).toList());
            return vo;
        }).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long save(RoleSaveDTO dto) {
        SysRole role;
        if (dto.getId() != null) {
            role = sysRoleMapper.selectById(dto.getId());
            if (role == null) {
                throw new BizException(ErrorCode.ROLE_NOT_FOUND);
            }
        } else {
            Long exists = sysRoleMapper.selectCount(Wrappers.<SysRole>lambdaQuery()
                    .eq(SysRole::getCode, dto.getCode()));
            if (exists != null && exists > 0) {
                throw new BizException(ErrorCode.PARAM_ERROR, "角色编码已存在");
            }
            role = new SysRole();
        }
        role.setCode(dto.getCode());
        role.setName(dto.getName());
        role.setDescription(dto.getDescription());
        role.setDataScope(dto.getDataScope() == null ? 1 : dto.getDataScope());
        role.setSort(dto.getSort() == null ? 0 : dto.getSort());
        role.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        if (role.getId() == null) {
            sysRoleMapper.insert(role);
        } else {
            sysRoleMapper.updateById(role);
        }
        if (dto.getPermissionIds() != null) {
            sysRolePermissionMapper.delete(Wrappers.<SysRolePermission>lambdaQuery()
                    .eq(SysRolePermission::getRoleId, role.getId()));
            for (Long permissionId : dto.getPermissionIds().stream().distinct().toList()) {
                SysRolePermission relation = new SysRolePermission();
                relation.setRoleId(role.getId());
                relation.setPermissionId(permissionId);
                sysRolePermissionMapper.insert(relation);
            }
        }
        return role.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long roleId) {
        Long inUse = sysUserRoleMapper.selectCount(Wrappers.<SysUserRole>lambdaQuery()
                .eq(SysUserRole::getRoleId, roleId));
        if (inUse != null && inUse > 0) {
            throw new BizException(ErrorCode.ROLE_IN_USE);
        }
        sysRoleMapper.deleteById(roleId);
        sysRolePermissionMapper.delete(Wrappers.<SysRolePermission>lambdaQuery()
                .eq(SysRolePermission::getRoleId, roleId));
    }

    /** 权限树（管理端角色编辑使用） */
    public List<PermissionVO> permissionTree() {
        List<SysPermission> all = sysPermissionMapper.selectList(Wrappers.<SysPermission>lambdaQuery()
                .orderByAsc(SysPermission::getSort, SysPermission::getId));
        Map<Long, PermissionVO> nodeMap = new HashMap<>();
        for (SysPermission permission : all) {
            nodeMap.put(permission.getId(), toVo(permission));
        }
        List<PermissionVO> roots = new ArrayList<>();
        for (SysPermission permission : all) {
            PermissionVO node = nodeMap.get(permission.getId());
            Long parentId = permission.getParentId();
            if (parentId == null || parentId == 0 || !nodeMap.containsKey(parentId)) {
                roots.add(node);
            } else {
                PermissionVO parent = nodeMap.get(parentId);
                if (parent.getChildren() == null) {
                    parent.setChildren(new ArrayList<>());
                }
                parent.getChildren().add(node);
            }
        }
        roots.sort(Comparator.comparing(v -> v.getSort() == null ? 0 : v.getSort()));
        return roots;
    }

    public Set<Long> userRoleIds(Long userId) {
        return sysUserRoleMapper.selectList(Wrappers.<SysUserRole>lambdaQuery()
                        .eq(SysUserRole::getUserId, userId)).stream()
                .map(SysUserRole::getRoleId).collect(Collectors.toSet());
    }

    private PermissionVO toVo(SysPermission permission) {
        PermissionVO vo = new PermissionVO();
        vo.setId(permission.getId());
        vo.setParentId(permission.getParentId());
        vo.setCode(permission.getCode());
        vo.setName(permission.getName());
        vo.setType(permission.getType());
        vo.setModule(permission.getModule());
        vo.setPath(permission.getPath());
        vo.setIcon(permission.getIcon());
        vo.setSort(permission.getSort());
        return vo;
    }
}
