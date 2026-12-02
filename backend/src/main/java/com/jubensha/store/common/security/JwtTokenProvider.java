package com.jubensha.store.common.security;

import com.jubensha.store.common.constant.SecurityConstants;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 令牌生成与解析。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

    private final JwtProperties jwtProperties;

    private SecretKey secretKey;

    @PostConstruct
    public void init() {
        String secret = jwtProperties.getSecret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("jwt.secret 未配置：请通过环境变量 JWT_SECRET 注入");
        }
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("jwt.secret 长度必须不少于 32 字节，请通过环境变量 JWT_SECRET 配置");
        }
        this.secretKey = Keys.hmacShaKeyFor(bytes);
    }

    /** 生成访问令牌 */
    public String generateToken(LoginUser loginUser) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + jwtProperties.getExpireSeconds() * 1000);
        return Jwts.builder()
                .subject(String.valueOf(loginUser.getUserId()))
                .claim(SecurityConstants.CLAIM_USERNAME, loginUser.getUsername())
                .claim(SecurityConstants.CLAIM_USER_ID, loginUser.getUserId())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(secretKey)
                .compact();
    }

    /** 解析令牌，非法或过期时抛出 JwtException */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public Long getUserId(String token) {
        Object uid = parse(token).get(SecurityConstants.CLAIM_USER_ID);
        return uid == null ? Long.valueOf(parse(token).getSubject()) : Long.valueOf(String.valueOf(uid));
    }

    /** 解析并返回 null（不抛异常），供过滤器使用 */
    public Claims parseQuietly(String token) {
        try {
            return parse(token);
        } catch (ExpiredJwtException e) {
            log.debug("令牌已过期: {}", e.getMessage());
            return null;
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("令牌非法: {}", e.getMessage());
            return null;
        }
    }

    /** 剩余有效秒数，用于登出时写入黑名单 */
    public long getRemainingSeconds(String token) {
        try {
            Date expiration = parse(token).getExpiration();
            long remaining = (expiration.getTime() - System.currentTimeMillis()) / 1000;
            return Math.max(remaining, 0);
        } catch (Exception e) {
            return 0;
        }
    }

    public long getExpireSeconds() {
        return jwtProperties.getExpireSeconds();
    }

    public String resolveToken(String header) {
        String prefix = jwtProperties.getPrefix();
        if (header == null || header.isBlank()) {
            return null;
        }
        if (prefix != null && !prefix.isBlank() && header.startsWith(prefix)) {
            return header.substring(prefix.length()).trim();
        }
        return header.trim();
    }
}
