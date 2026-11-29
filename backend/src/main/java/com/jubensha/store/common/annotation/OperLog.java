package com.jubensha.store.common.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志注解。用于记录管理端的关键写操作（剧本上下架、退款、排班、配置修改等）。
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperLog {

    /** 所属模块，如「剧本库」 */
    String module() default "";

    /** 操作描述，如「上架剧本」 */
    String operation() default "";

    /** 是否记录请求参数 */
    boolean saveParams() default true;
}
