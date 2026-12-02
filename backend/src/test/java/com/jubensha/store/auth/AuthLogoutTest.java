package com.jubensha.store.auth;

import com.jubensha.store.auth.service.impl.AuthServiceImpl;
import com.jubensha.store.common.cache.KeyValueStore;
import com.jubensha.store.common.constant.SecurityConstants;
import com.jubensha.store.common.security.JwtTokenProvider;
import com.jubensha.store.common.security.UserDetailsServiceImpl;
import com.jubensha.store.marketing.service.CouponService;
import com.jubensha.store.dm.mapper.DmProfileMapper;
import com.jubensha.store.member.mapper.MemberLevelMapper;
import com.jubensha.store.member.mapper.MemberMapper;
import com.jubensha.store.member.service.MemberService;
import com.jubensha.store.system.service.MessageService;
import com.jubensha.store.user.mapper.SysRoleMapper;
import com.jubensha.store.user.mapper.SysUserMapper;
import com.jubensha.store.user.mapper.SysUserRoleMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 登出黑名单写入测试：恢复删除必须按 SHA-256 摘要键撤销令牌。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("登出令牌撤销")
class AuthLogoutTest {

    @Mock private SysUserMapper sysUserMapper;
    @Mock private SysRoleMapper sysRoleMapper;
    @Mock private SysUserRoleMapper sysUserRoleMapper;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private UserDetailsServiceImpl userDetailsService;
    @Mock private MemberService memberService;
    @Mock private MemberMapper memberMapper;
    @Mock private MemberLevelMapper memberLevelMapper;
    @Mock private DmProfileMapper dmProfileMapper;
    @Mock private CouponService couponService;
    @Mock private MessageService messageService;
    @Mock private KeyValueStore keyValueStore;

    @InjectMocks
    private AuthServiceImpl authService;

    private String sha256Hex(String value) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    @DisplayName("登出按 SHA-256 摘要写入黑名单并设置剩余有效期")
    void logoutWritesSha256BlacklistKey() throws Exception {
        String token = "header.payload.signature";
        when(jwtTokenProvider.getRemainingSeconds(token)).thenReturn(3600L);

        authService.logout(token);

        verify(keyValueStore).set(eq(SecurityConstants.TOKEN_BLACKLIST_PREFIX + sha256Hex(token)),
                eq("1"), any(Duration.class));
    }

    @Test
    @DisplayName("黑名单写入失败时显式抛错，不静默放行")
    void logoutFailsLoudlyWhenStoreUnavailable() {
        String token = "header.payload.signature";
        when(jwtTokenProvider.getRemainingSeconds(token)).thenReturn(3600L);
        doThrow(new RuntimeException("redis down")).when(keyValueStore)
                .set(anyString(), anyString(), any(Duration.class));

        assertThatThrownBy(() -> authService.logout(token))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("撤销失败");
    }

    @Test
    @DisplayName("已过期令牌无需写黑名单")
    void expiredTokenSkipsBlacklist() {
        String token = "expired.token";
        when(jwtTokenProvider.getRemainingSeconds(token)).thenReturn(0L);

        assertThatCode(() -> authService.logout(token)).doesNotThrowAnyException();
        verify(keyValueStore, org.mockito.Mockito.never()).set(anyString(), anyString(), any(Duration.class));
    }
}
