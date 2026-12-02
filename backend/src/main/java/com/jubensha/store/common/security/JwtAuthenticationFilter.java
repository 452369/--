package com.jubensha.store.common.security;

import com.jubensha.store.common.constant.SecurityConstants;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.jubensha.store.common.cache.KeyValueStore;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * JWT 认证过滤器。
 * <p>流程：解析请求头 -> 校验黑名单 -> 解析令牌 -> 加载 LoginUser -> 写入 SecurityContext。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final UserDetailsServiceImpl userDetailsService;
    private final KeyValueStore keyValueStore;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = jwtTokenProvider.resolveToken(request.getHeader(SecurityConstants.TOKEN_HEADER));
        if (StringUtils.hasText(token) && SecurityContextHolder.getContext().getAuthentication() == null) {
            Claims claims = jwtTokenProvider.parseQuietly(token);
            if (claims != null && !isBlacklisted(token)) {
                try {
                    Long userId = Long.valueOf(String.valueOf(claims.get(SecurityConstants.CLAIM_USER_ID)));
                    LoginUser loginUser = userDetailsService.loadUserById(userId);
                    if (loginUser.isEnabled()) {
                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities());
                        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    } else {
                        log.warn("账号已被禁用，拒绝请求: userId={}", userId);
                    }
                } catch (Exception e) {
                    log.debug("装配登录用户失败: {}", e.getMessage());
                    SecurityContextHolder.clearContext();
                }
            }
        }
        chain.doFilter(request, response);
    }

    private boolean isBlacklisted(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            String digest = HexFormat.of().formatHex(hash);
            return keyValueStore.hasKey(SecurityConstants.TOKEN_BLACKLIST_PREFIX + digest);
        } catch (Exception e) {
            // 撤销状态不可用时必须拒绝令牌，避免已登出令牌继续生效
            log.error("令牌黑名单校验失败，拒绝该令牌", e);
            throw new org.springframework.security.authentication.AuthenticationServiceException(
                    "令牌撤销状态不可用", e);
        }
    }
}
