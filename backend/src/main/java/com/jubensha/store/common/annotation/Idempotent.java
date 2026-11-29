package com.jubensha.store.common.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 幂等控制注解。
 *
 * <p>被标注的接口在一次成功/失败的处理周期内只允许执行一次：</p>
 * <ol>
 *   <li>优先使用请求头 {@code X-Idem-Key}；</li>
 *   <li>未携带时自动降级为 {@code userId + method + 参数摘要}；</li>
 *   <li>业务抛异常时释放键，允许用户修正后重试。</li>
 * </ol>
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Idempotent {

    /** 业务前缀，便于在 Redis 中归类排查 */
    String prefix() default "";

    /** 键保留秒数，0 表示使用全局配置 */
    long expireSeconds() default 0;

    /** 重复请求时的提示文案，空表示使用默认错误码文案 */
    String message() default "";

    /**
     * 当请求未携带 {@code X-Idem-Key} 时，是否退化为「用户ID + 方法 + 参数摘要」做幂等。
     *
     * <p>默认 {@code false}：因为参数摘要无法区分「同一次用户操作的网络重试」与
     * 「两次参数恰好相同的合法操作」（例如连续为同一 DM 同一时段排班、连续开两台同样的散客局），
     * 会把后者误判为重复请求。开启后请确认该接口的相同参数请求确实都是重复提交。</p>
     */
    boolean fallbackDigest() default false;
}
