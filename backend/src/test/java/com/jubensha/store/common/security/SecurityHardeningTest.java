package com.jubensha.store.common.security;

import com.jubensha.store.common.cache.KeyValueStore;
import com.jubensha.store.common.config.PaySecurityConfig;
import com.jubensha.store.common.config.RedisConfig;
import com.jubensha.store.common.constant.SecurityConstants;
import com.jubensha.store.order.service.payment.MockPaymentGateway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 安全加固回归测试：JWT 密钥、黑名单 fail-closed、支付回调验签、Redis 反序列化。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("安全加固回归")
class SecurityHardeningTest {

    @Mock
    private JwtTokenProvider jwtTokenProvider;
    @Mock
    private UserDetailsServiceImpl userDetailsService;
    @Mock
    private KeyValueStore keyValueStore;

    @InjectMocks
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private String sha256Hex(String value) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8)));
    }

    private String hmacHex(String secret, String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    @DisplayName("JWT 密钥缺失或过短时启动失败")
    void jwtProviderRejectsMissingAndShortSecret() {
        JwtProperties missing = new JwtProperties();
        JwtTokenProvider provider = new JwtTokenProvider(missing);
        assertThatThrownBy(provider::init)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");

        JwtProperties shortSecret = new JwtProperties();
        shortSecret.setSecret("too-short");
        JwtTokenProvider shortProvider = new JwtTokenProvider(shortSecret);
        assertThatThrownBy(shortProvider::init)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32");
    }

    @Test
    @DisplayName("JWT 密钥注入后可正常签发并解析令牌")
    void jwtProviderSignsAndParsesWithInjectedSecret() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("integration-test-secret-key-2026-very-long-random-value");
        properties.setExpireSeconds(3600);
        JwtTokenProvider provider = new JwtTokenProvider(properties);
        provider.init();

        LoginUser user = LoginUser.builder().userId(7L).username("player01").build();
        String token = provider.generateToken(user);

        assertThat(provider.parseQuietly(token)).isNotNull();
        assertThat(provider.getUserId(token)).isEqualTo(7L);
    }

    @Test
    @DisplayName("黑名单键使用 SHA-256 摘要而不是 hashCode")
    void blacklistUsesSha256Digest() throws Exception {
        String token = "header.payload.signature";
        String key = SecurityConstants.TOKEN_BLACKLIST_PREFIX + sha256Hex(token);
        when(keyValueStore.hasKey(key)).thenReturn(true);

        Boolean result = ReflectionTestUtils.invokeMethod(jwtAuthenticationFilter, "isBlacklisted", token);

        assertThat(result).isTrue();
        verify(keyValueStore).hasKey(key);
        verify(keyValueStore, never()).hasKey(SecurityConstants.TOKEN_BLACKLIST_PREFIX
                + Integer.toHexString(token.hashCode()));
    }

    @Test
    @DisplayName("黑名单存储不可用时 fail-closed 拒绝令牌")
    void blacklistFailureFailsClosed() {
        when(keyValueStore.hasKey(anyString())).thenThrow(new RuntimeException("redis down"));

        assertThatThrownBy(() -> ReflectionTestUtils.invokeMethod(
                jwtAuthenticationFilter, "isBlacklisted", "any.token.value"))
                .isInstanceOf(AuthenticationServiceException.class);
    }

    @Test
    @DisplayName("模拟支付网关使用 HMAC 校验回调签名")
    void mockPaymentGatewayVerifiesHmacSign() throws Exception {
        MockPaymentGateway gateway = new MockPaymentGateway();
        String secret = "callback-secret-for-unit-test";
        ReflectionTestUtils.setField(gateway, "callbackSecret", secret);

        String orderNo = "ORDER202611300001";
        BigDecimal amount = new BigDecimal("128.00");
        String idemKey = "PAY_ORDER202611300001";
        String payload = orderNo + "|" + amount.toPlainString() + "|" + idemKey;
        String sign = hmacHex(secret, payload);

        assertThat(gateway.verifySign(orderNo, amount, idemKey, sign)).isTrue();
        assertThat(gateway.verifySign(orderNo, amount, idemKey, sign.toUpperCase())).isTrue();
        assertThat(gateway.verifySign(orderNo, amount, idemKey, "deadbeef")).isFalse();
        assertThat(gateway.verifySign(orderNo, amount, idemKey, null)).isFalse();
    }

    @Test
    @DisplayName("生产环境禁止 mock 支付通道，非 prod 允许")
    void paySecurityConfigRejectsProdMock() {
        Environment defaultEnv = mock(Environment.class);
        when(defaultEnv.getActiveProfiles()).thenReturn(new String[0]);
        PaySecurityConfig config = new PaySecurityConfig(defaultEnv);
        ReflectionTestUtils.setField(config, "channel", "mock");

        Environment prodEnv = mock(Environment.class);
        when(prodEnv.getActiveProfiles()).thenReturn(new String[]{"prod"});
        PaySecurityConfig prodConfig = new PaySecurityConfig(prodEnv);
        ReflectionTestUtils.setField(prodConfig, "channel", "MOCK");
        assertThatThrownBy(prodConfig::checkProductionChannel)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("mock");

        Environment devEnv = mock(Environment.class);
        when(devEnv.getActiveProfiles()).thenReturn(new String[]{"dev"});
        PaySecurityConfig devConfig = new PaySecurityConfig(devEnv);
        ReflectionTestUtils.setField(devConfig, "channel", "mock");
        assertThatCode(devConfig::checkProductionChannel).doesNotThrowAnyException();

        assertThatCode(config::checkProductionChannel).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Redis 序列化不再写入 @class 类型信息")
    void redisSerializerDoesNotWriteClassType() {
        RedisTemplate<String, Object> template = new RedisConfig().redisTemplate(mock(RedisConnectionFactory.class));

        assertThat(template.getValueSerializer()).isInstanceOf(GenericJackson2JsonRedisSerializer.class);
        @SuppressWarnings("unchecked")
        RedisSerializer<Object> serializer = (RedisSerializer<Object>) template.getValueSerializer();
        byte[] bytes = serializer.serialize(Map.of("name", "test"));
        assertThat(new String(bytes, StandardCharsets.UTF_8)).doesNotContain("@class");
    }
}
