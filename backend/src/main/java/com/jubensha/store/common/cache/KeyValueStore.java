package com.jubensha.store.common.cache;

import java.time.Duration;
import java.util.Optional;

/**
 * 键值存储抽象。
 *
 * <p>系统对「幂等键、令牌黑名单、分布式锁、热门缓存」的需求只依赖下面这 7 个原子操作，
 * 因此抽成接口后可以有两种实现：</p>
 * <ul>
 *   <li>{@link RedisKeyValueStore}：生产实现，跨实例共享，用于多副本部署；</li>
 *   <li>{@link InMemoryKeyValueStore}：本地/单机实现，无需安装 Redis 即可跑通全部业务流程。</li>
 * </ul>
 * 通过 §app.redis.enabled§ 开关切换，业务代码零改动。
 */
public interface KeyValueStore {

    /** 仅当 key 不存在时写入并设置过期时间，返回是否写入成功（幂等/加锁的原子原语） */
    boolean setIfAbsent(String key, String value, Duration ttl);

    /** 读取值 */
    Optional<String> get(String key);

    /** 无条件写入并设置过期时间 */
    void set(String key, String value, Duration ttl);

    /** 删除，返回是否真的删除成功 */
    boolean delete(String key);

    /** 是否存在 */
    boolean hasKey(String key);

    /**
     * 自增计数；key 首次创建时设置过期时间。
     *
     * @return 自增后的值
     */
    long increment(String key, Duration ttlOnFirstCreate);

    /** 值等于期望值时才删除（安全释放锁） */
    boolean compareAndDelete(String key, String expectedValue);

    /** 当前实现名称，用于启动日志与健康检查展示 */
    String implementation();
}
