package com.jubensha.store.common.security;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.user.entity.SysUser;
import com.jubensha.store.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * Spring Security 用户加载：把数据库用户装配为 {@link LoginUser}（含角色与权限）。
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final SysUserMapper sysUserMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = sysUserMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, username)
                .last("limit 1"));
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在: " + username);
        }
        return buildLoginUser(user);
    }

    /**
     * 按用户 ID 加载（JWT 过滤器使用，避免每次解析用户名）。
     */
    public LoginUser loadUserById(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        return buildLoginUser(user);
    }

    private LoginUser buildLoginUser(SysUser user) {
        Set<String> roles = nullSafe(sysUserMapper.selectRoleCodes(user.getId()));
        Set<String> permissions = nullSafe(sysUserMapper.selectPermissionCodes(user.getId()));
        return LoginUser.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .password(user.getPassword())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .status(user.getStatus())
                .roles(roles)
                .permissions(permissions)
                .build();
    }

    private Set<String> nullSafe(Set<String> values) {
        return values == null ? new java.util.HashSet<>() : values;
    }
}
