package com.jubensha.store.common.cache;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 基于 JVM 内存的键值实现（§app.redis.enabled=false§ 时生效）。
 *
 * <p><b>适用场景</b>：本地开发、单机部署、演示环境 —— 无需安装 Redis 即可跑通全部业务流程
 * （幂等、锁、黑名单、缓存语义完全一致）。</p>
 *
 * <p><b>不适用场景</b>：多实例部署。此时幂等键与分布式锁只在单个 JVM 内有效，
 * 跨实例的并发占座/重复提交保护会退化为各实例独立，请务必开启 Redis
 * （生产默认值 §app.redis.enabled=true§）。</p>
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "false")
public class InMemoryKeyValueStore implements KeyValueStore {

    private record Entry(String value, long expireAtMillis) {
        boolean expired() {
            return expireAtMillis > 0 && System.currentTimeMillis() > expireAtMillis;
        }
    }

    private final Map<String, Entry> store = new ConcurrentHashMap<>();

    @Override
    public boolean setIfAbsent(String key, String value, Duration ttl) {
        long expireAt = expiryOf(ttl);
        synchronized (store) {
            Entry existing = store.get(key);
            if (existing != null && !existing.expired()) {
                return false;
            }
            store.put(key, new Entry(value, expireAt));
            return true;
        }
    }

    @Override
    public Optional<String> get(String key) {
        Entry entry = store.get(key);
        if (entry == null) {
            return Optional.empty();
        }
        if (entry.expired()) {
            store.remove(key);
            return Optional.empty();
        }
        return Optional.of(entry.value());
    }

    @Override
    public void set(String key, String value, Duration ttl) {
        store.put(key, new Entry(value, expiryOf(ttl)));
    }

    @Override
    public boolean delete(String key) {
        return store.remove(key) != null;
    }

    @Override
    public boolean hasKey(String key) {
        return get(key).isPresent();
    }

    @Override
    public synchronized long increment(String key, Duration ttlOnFirstCreate) {
        Entry entry = store.get(key);
        long next;
        long expireAt;
        if (entry == null || entry.expired()) {
            next = 1L;
            expireAt = expiryOf(ttlOnFirstCreate);
        } else {
            next = Long.parseLong(entry.value()) + 1;
            expireAt = entry.expireAtMillis();
        }
        store.put(key, new Entry(String.valueOf(next), expireAt));
        return next;
    }

    @Override
    public boolean compareAndDelete(String key, String expectedValue) {
        synchronized (store) {
            Entry existing = store.get(key);
            if (existing == null || existing.expired() || !existing.value().equals(expectedValue)) {
                return false;
            }
            store.remove(key);
            return true;
        }
    }

    @Override
    public String implementation() {
        return "InMemory(单机)";
    }

    /** 定时清理过期键，避免长期运行内存增长 */
    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void evictExpired() {
        List<String> expired = store.entrySet().stream()
                .filter(e -> e.getValue().expired())
                .map(Map.Entry::getKey)
                .toList();
        expired.forEach(store::remove);
        if (!expired.isEmpty()) {
            log.debug("内存键值存储清理过期键 {} 个，剩余 {}", expired.size(), store.size());
        }
    }

    private long expiryOf(Duration ttl) {
        return ttl == null || ttl.isZero() || ttl.isNegative()
                ? 0L : System.currentTimeMillis() + ttl.toMillis();
    }
}
