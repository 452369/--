package com.jubensha.store.common.constant;

/**
 * 安全相关常量。
 */
public final class SecurityConstants {

    private SecurityConstants() {
    }

    /** 令牌请求头 */
    public static final String TOKEN_HEADER = "Authorization";
    /** 令牌前缀 */
    public static final String TOKEN_PREFIX = "Bearer ";
    /** 幂等键请求头 */
    public static final String IDEMPOTENT_HEADER = "X-Idem-Key";
    /** 链路追踪请求头 */
    public static final String TRACE_HEADER = "X-Trace-Id";

    public static final String CLAIM_USER_ID = "uid";
    public static final String CLAIM_USERNAME = "uname";
    public static final String CLAIM_USER_TYPE = "utype";

    /** 令牌黑名单前缀（登出后未过期的令牌） */
    public static final String TOKEN_BLACKLIST_PREFIX = "auth:blacklist:";

    /** 超级管理员角色编码 */
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_MANAGER = "MANAGER";
    public static final String ROLE_STAFF = "STAFF";
    public static final String ROLE_DM = "DM";
    public static final String ROLE_PLAYER = "PLAYER";
}
