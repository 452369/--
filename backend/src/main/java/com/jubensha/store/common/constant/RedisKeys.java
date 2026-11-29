package com.jubensha.store.common.constant;

/**
 * Redis Key 统一管理，避免散落在各处的魔法字符串。
 */
public final class RedisKeys {

    private RedisKeys() {
    }

    private static final String NS = "jbs:";

    /** 幂等键：jbs:idem:{key} */
    public static String idempotent(String key) {
        return NS + "idem:" + key;
    }

    /** 拼局占座分布式锁：jbs:lock:group:{groupId} */
    public static String groupLock(Long groupId) {
        return NS + "lock:group:" + groupId;
    }

    /** 通用分布式锁 */
    public static String lock(String biz, Object id) {
        return NS + "lock:" + biz + ":" + id;
    }

    /** 优惠券核销锁 */
    public static String couponLock(Long memberCouponId) {
        return NS + "lock:coupon:" + memberCouponId;
    }

    /** 热门剧本缓存 */
    public static final String HOT_SCRIPTS = NS + "cache:script:hot";
    /** 榜单缓存 */
    public static String ranking(String type) {
        return NS + "cache:ranking:" + type;
    }
    /** 剧本详情缓存 */
    public static String scriptDetail(Long scriptId) {
        return NS + "cache:script:detail:" + scriptId;
    }
    /** 今日概览缓存 */
    public static final String STAT_OVERVIEW = NS + "cache:stat:overview";
    /** 登录失败次数 */
    public static String loginFail(String username) {
        return NS + "auth:fail:" + username;
    }
    /** 接口限流计数：jbs:rate:{key} */
    public static String rateLimit(String key) {
        return NS + "rate:" + key;
    }
    /** 图形验证码答案：jbs:captcha:{key} */
    public static String captcha(String key) {
        return NS + "captcha:" + key;
    }
}
