package com.jubensha.store.common.lock;

import com.jubensha.store.common.cache.KeyValueStore;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * 分布式锁。
 *
 * <p>基于 {@link KeyValueStore} 的 SETNX 语义实现，用于并发占座、优惠券核销、订单支付等
 * 「先查后改」场景。数据库乐观锁（version）作为最后一道防线。</p>
 *
 * <p>锁的可见范围取决于底层实现：Redis 实现为跨实例互斥；内存实现（app.redis.enabled=false）
 * 为单 JVM 互斥，仅用于本地开发与单机部署。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DistributedLock {

    private final KeyValueStore keyValueStore;

    /**
     * 尝试加锁。
     *
     * @param key          锁键
     * @param waitSeconds  最长等待秒数
     * @param leaseSeconds 锁自动过期秒数（防止死锁）
     * @return 锁持有者标识；获取失败返回 null
     */
    public String tryLock(String key, long waitSeconds, long leaseSeconds) {
        String token = UUID.randomUUID().toString();
        long deadline = System.currentTimeMillis() + waitSeconds * 1000;
        do {
            if (keyValueStore.setIfAbsent(key, token, Duration.ofSeconds(leaseSeconds))) {
                return token;
            }
            try {
                TimeUnit.MILLISECONDS.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        } while (System.currentTimeMillis() < deadline);
        return null;
    }

    public void unlock(String key, String token) {
        if (token == null) {
            return;
        }
        try {
            keyValueStore.compareAndDelete(key, token);
        } catch (Exception e) {
            log.warn("释放分布式锁失败 key={} err={}", key, e.getMessage());
        }
    }

    /** 加锁执行业务；获取不到锁时抛出 {@link ErrorCode#LOCK_ACQUIRE_FAILED}。 */
    public <T> T executeWithLock(String key, long waitSeconds, long leaseSeconds, Supplier<T> action) {
        String token = tryLock(key, waitSeconds, leaseSeconds);
        if (token == null) {
            throw new BizException(ErrorCode.LOCK_ACQUIRE_FAILED);
        }
        try {
            return action.get();
        } finally {
            unlock(key, token);
        }
    }

    public void executeWithLock(String key, long waitSeconds, long leaseSeconds, Runnable action) {
        executeWithLock(key, waitSeconds, leaseSeconds, () -> {
            action.run();
            return null;
        });
    }
}
