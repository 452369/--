package com.jubensha.store.common.cache;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collections;
import java.util.Optional;

/**
 * 基于 Redis 的键值实现（默认实现，适配多实例部署）。
 *
 * <p>释放锁使用 Lua 脚本比对持有者标识，避免误删他人锁。</p>
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "true", matchIfMissing = true)
public class RedisKeyValueStore implements KeyValueStore {

    private static final String COMPARE_AND_DELETE_LUA =
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end";

    private static final DefaultRedisScript<Long> SCRIPT =
            new DefaultRedisScript<>(COMPARE_AND_DELETE_LUA, Long.class);

    private final StringRedisTemplate redisTemplate;

    @Override
    public boolean setIfAbsent(String key, String value, Duration ttl) {
        return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(key, value, ttl));
    }

    @Override
    public Optional<String> get(String key) {
        return Optional.ofNullable(redisTemplate.opsForValue().get(key));
    }

    @Override
    public void set(String key, String value, Duration ttl) {
        redisTemplate.opsForValue().set(key, value, ttl);
    }

    @Override
    public boolean delete(String key) {
        return Boolean.TRUE.equals(redisTemplate.delete(key));
    }

    @Override
    public boolean hasKey(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    @Override
    public long increment(String key, Duration ttlOnFirstCreate) {
        Long value = redisTemplate.opsForValue().increment(key);
        if (value != null && value == 1L) {
            redisTemplate.expire(key, ttlOnFirstCreate);
        }
        return value == null ? 0L : value;
    }

    @Override
    public boolean compareAndDelete(String key, String expectedValue) {
        Long result = redisTemplate.execute(SCRIPT, Collections.singletonList(key), expectedValue);
        return result != null && result > 0;
    }

    @Override
    public String implementation() {
        return "Redis";
    }
}
