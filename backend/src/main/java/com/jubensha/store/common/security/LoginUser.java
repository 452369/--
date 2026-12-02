package com.jubensha.store.common.security;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 登录用户上下文。同时承载 RBAC 的 角色(ROLE_xxx) 与 权限(xxx:yyy) 两种授权标识。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginUser implements UserDetails, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long userId;
    private String username;
    @JsonIgnore
    private String password;
    private String nickname;
    private String avatar;
    private Integer status;

    /** 角色编码，如 ADMIN/MANAGER/DM/PLAYER */
    @Builder.Default
    private Set<String> roles = new HashSet<>();

    /** 权限标识，如 script:create */
    @Builder.Default
    private Set<String> permissions = new HashSet<>();

    /** DM 档案 ID（若该用户是 DM） */
    private Long dmId;

    /** 会员 ID（若该用户开通会员） */
    private Long memberId;

    @JsonIgnore
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        Set<GrantedAuthority> authorities = new HashSet<>();
        if (roles != null) {
            authorities.addAll(roles.stream()
                    .map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                    .collect(Collectors.toSet()));
        }
        if (permissions != null) {
            authorities.addAll(permissions.stream()
                    .map(SimpleGrantedAuthority::new)
                    .collect(Collectors.toSet()));
        }
        return authorities.isEmpty() ? Collections.emptyList() : authorities;
    }

    @JsonIgnore
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @JsonIgnore
    @Override
    public boolean isAccountNonLocked() {
        return status == null || status == 1;
    }

    @JsonIgnore
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @JsonIgnore
    @Override
    public boolean isEnabled() {
        return status == null || status == 1;
    }

    public boolean hasRole(String role) {
        return roles != null && roles.contains(role);
    }

    public boolean hasPermission(String code) {
        return permissions != null && permissions.contains(code);
    }

    public boolean isAdmin() {
        return hasRole("ADMIN");
    }
}
