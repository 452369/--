package com.jubensha.store.common.security;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 配置项（application.yml -> jwt.*）。
 */
@Data
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {

    /** 签名密钥，长度需 >= 32 字节（HS256） */
    private String secret = "jubensha-store-default-secret-key-please-override-in-production-2024";

    /** 访问令牌有效期（秒），默认 24 小时 */
    private long expireSeconds = 86400L;

    /** 请求头名称 */
    private String header = "Authorization";

    /** 令牌前缀 */
    private String prefix = "Bearer ";
}
