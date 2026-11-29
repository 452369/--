package com.jubensha.store.common.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口限流：基于 KeyValueStore 的固定窗口计数。
 *
 * <p>默认按客户端 IP 维度限流；窗口内计数超过 {@link #maxCount()} 时抛出 42900（请求过于频繁）。</p>
 * <p>与 {@code @Idempotent} 的区别：幂等防的是「重复提交」，限流防的是「高频刷接口」。</p>
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

    /** 限流键前缀，同一 prefix 共享命名空间 */
    String prefix() default "rate";

    /** 窗口时长（秒），首次命中时开始计时 */
    int windowSeconds() default 3600;

    /** 窗口内允许的最大次数 */
    int maxCount() default 10;

    /** 命中限流时的提示文案 */
    String message() default "操作过于频繁，请稍后再试";
}
