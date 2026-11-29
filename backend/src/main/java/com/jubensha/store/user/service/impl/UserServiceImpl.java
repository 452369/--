package com.jubensha.store.user.service.impl;

import com.jubensha.store.user.service.UserService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.user.dto.UserQueryDTO;
import com.jubensha.store.user.dto.UserSaveDTO;
import com.jubensha.store.user.entity.SysRole;
import com.jubensha.store.user.entity.SysUser;
import com.jubensha.store.user.entity.SysUserRole;
import com.jubensha.store.user.mapper.SysRoleMapper;
import com.jubensha.store.user.mapper.SysUserMapper;
import com.jubensha.store.user.mapper.SysUserRoleMapper;
import com.jubensha.store.user.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户管理服务（管理端）。
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final PasswordEncoder passwordEncoder;

    public PageResult<UserVO> page(UserQueryDTO query) {
        LambdaQueryWrapper<SysUser> wrapper = Wrappers.<SysUser>lambdaQuery()
                .eq(query.getStatus() != null, SysUser::getStatus, query.getStatus());
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            String kw = query.getKeyword();
            wrapper.and(w -> w.like(SysUser::getUsername, kw)
                    .or().like(SysUser::getNickname, kw)
                    .or().like(SysUser::getPhone, kw));
        }
        if (query.getRoleCode() != null && !query.getRoleCode().isBlank()) {
            SysRole role = sysRoleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                    .eq(SysRole::getCode, query.getRoleCode()).last("limit 1"));
            if (role == null) {
                return PageResult.empty(query.currentPage(), query.pageSize());
            }
            List<Long> userIds = sysUserRoleMapper.selectList(Wrappers.<SysUserRole>lambdaQuery()
                            .eq(SysUserRole::getRoleId, role.getId())).stream()
                    .map(SysUserRole::getUserId).toList();
            if (userIds.isEmpty()) {
                return PageResult.empty(query.currentPage(), query.pageSize());
            }
            wrapper.in(SysUser::getId, userIds);
        }
        wrapper.orderByDesc(SysUser::getId);
        Page<SysUser> page = sysUserMapper.selectPage(query.toPage(SysUser.class, "id"), wrapper);

        Map<Long, SysRole> roleMap = loadRoleMap();
        return PageResult.of(page, user -> toVo(user, roleMap));
    }

    public UserVO get(Long id) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        return toVo(user, loadRoleMap());
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, UserSaveDTO dto, boolean isAdmin) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        user.setNickname(dto.getNickname());
        user.setRealName(dto.getRealName());
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        // avatar / remark 用「传了才改」的语义：
        // 管理端资料表单并不包含这两项，无条件覆盖会把用户自己上传的头像清空
        if (dto.getAvatar() != null) {
            user.setAvatar(dto.getAvatar());
        }
        if (dto.getGender() != null) {
            user.setGender(dto.getGender());
        }
        if (dto.getStatus() != null) {
            user.setStatus(dto.getStatus());
        }
        if (dto.getRemark() != null) {
            user.setRemark(dto.getRemark());
        }
        sysUserMapper.updateById(user);
        if (isAdmin && dto.getRoleIds() != null) {
            assignRoles(id, dto.getRoleIds());
        }
    }

    public void updateStatus(Long id, Integer status) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        if (id == 1L && status != null && status == 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "超级管理员账号不可禁用");
        }
        user.setStatus(status);
        sysUserMapper.updateById(user);
    }

    @Transactional(rollbackFor = Exception.class)
    public void assignRoles(Long userId, List<Long> roleIds) {
        sysUserRoleMapper.delete(Wrappers.<SysUserRole>lambdaQuery().eq(SysUserRole::getUserId, userId));
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        for (Long roleId : roleIds.stream().distinct().toList()) {
            SysUserRole relation = new SysUserRole();
            relation.setUserId(userId);
            relation.setRoleId(roleId);
            sysUserRoleMapper.insert(relation);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long userId, String newPassword) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        sysUserMapper.updateById(user);
    }

    private Map<Long, SysRole> loadRoleMap() {
        return sysRoleMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysRole::getId, r -> r, (a, b) -> a));
    }

    private UserVO toVo(SysUser user, Map<Long, SysRole> roleMap) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setRealName(user.getRealName());
        vo.setPhone(user.getPhone());
        vo.setEmail(user.getEmail());
        vo.setAvatar(user.getAvatar());
        vo.setGender(user.getGender());
        vo.setStatus(user.getStatus());
        vo.setLastLoginAt(user.getLastLoginAt());
        vo.setCreatedAt(user.getCreatedAt());
        Set<Long> roleIds = sysUserMapper.selectRoleIds(user.getId());
        List<String> codes = roleIds == null ? Collections.emptyList()
                : roleIds.stream().map(roleMap::get).filter(java.util.Objects::nonNull)
                        .map(SysRole::getCode).toList();
        List<String> names = roleIds == null ? Collections.emptyList()
                : roleIds.stream().map(roleMap::get).filter(java.util.Objects::nonNull)
                        .map(SysRole::getName).toList();
        vo.setRoles(codes);
        vo.setRoleNames(names);
        return vo;
    }
}
