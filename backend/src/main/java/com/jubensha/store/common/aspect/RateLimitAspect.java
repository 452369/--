package com.jubensha.store.common.aspect;

import com.jubensha.store.common.annotation.RateLimit;
import com.jubensha.store.common.cache.KeyValueStore;
import com.jubensha.store.common.constant.RedisKeys;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.common.util.IpUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;

/**
 * 接口限流切面：固定窗口计数（IP 维度）。
 *
 * <p>计数器由 {@link KeyValueStore#increment} 原子自增，首次创建时设置窗口 TTL；
 * 存储不可用时降级放行（限流是保护措施，不应阻断正常业务）。</p>
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class RateLimitAspect {

    private final KeyValueStore keyValueStore;

    @Around("@annotation(rateLimit)")
    public Object around(ProceedingJoinPoint point, RateLimit rateLimit) throws Throwable {
        String key = buildKey(rateLimit);
        if (key != null) {
            try {
                long count = keyValueStore.increment(key, Duration.ofSeconds(rateLimit.windowSeconds()));
                if (count > rateLimit.maxCount()) {
                    log.warn("[限流拦截] key={} count={} max={}", key, count, rateLimit.maxCount());
                    throw new BizException(ErrorCode.TOO_MANY_REQUESTS, rateLimit.message());
                }
            } catch (BizException e) {
                throw e;
            } catch (Exception e) {
                log.warn("限流计数失败，降级放行: {}", e.getMessage());
            }
        }
        return point.proceed();
    }

    /** 限流键：prefix + 客户端 IP；无请求上下文（如内部调用）则不限流 */
    private String buildKey(RateLimit rateLimit) {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return null;
        }
        HttpServletRequest request = attributes.getRequest();
        String ip = IpUtils.getClientIp(request);
        return RedisKeys.rateLimit(rateLimit.prefix() + ":" + ip);
    }
}
