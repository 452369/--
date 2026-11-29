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
            String digest = Integer.toHexString(token.hashCode());
            return keyValueStore.hasKey(SecurityConstants.TOKEN_BLACKLIST_PREFIX + digest);
        } catch (Exception e) {
            // 键值存储不可用时不应阻断鉴权，退化为"未黑名单"
            log.warn("令牌黑名单校验失败: {}", e.getMessage());
            return false;
        }
    }
}
