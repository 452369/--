package com.jubensha.store.common.aspect;

import com.jubensha.store.common.annotation.Idempotent;
import com.jubensha.store.common.cache.KeyValueStore;
import com.jubensha.store.common.config.AppProperties;
import com.jubensha.store.common.constant.RedisKeys;
import com.jubensha.store.common.constant.SecurityConstants;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.common.security.SecurityUtils;
import com.jubensha.store.common.util.JsonUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 幂等切面。
 *
 * <ol>
 *   <li>键优先取请求头 X-Idem-Key，其次取 用户ID + 方法签名 + 参数摘要；</li>
 *   <li>使用 {@link KeyValueStore#setIfAbsent} 抢占，抢占失败即判定为重复请求；</li>
 *   <li>业务异常时释放键（用户修正参数后可以重试），业务成功后保留到过期。</li>
 * </ol>
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class IdempotentAspect {

    private final KeyValueStore keyValueStore;
    private final AppProperties appProperties;

    @Around("@annotation(idempotent)")
    public Object around(ProceedingJoinPoint point, Idempotent idempotent) throws Throwable {
        if (!appProperties.getIdempotent().isEnabled()) {
            return point.proceed();
        }

        String key = buildKey(point, idempotent);
        if (key == null) {
            // 未携带 X-Idem-Key 且未开启参数摘要兜底：不做幂等校验，直接放行
            return point.proceed();
        }
        long expire = idempotent.expireSeconds() > 0
                ? idempotent.expireSeconds()
                : appProperties.getIdempotent().getExpireSeconds();

        boolean acquired = keyValueStore.setIfAbsent(key, "1", Duration.ofSeconds(expire));
        if (!acquired) {
            log.warn("[幂等拦截] 重复请求 key={}", key);
            throw new BizException(ErrorCode.DUPLICATE_REQUEST,
                    StringUtils.defaultIfBlank(idempotent.message(), ErrorCode.DUPLICATE_REQUEST.getMessage()));
        }

        try {
            return point.proceed();
        } catch (Throwable throwable) {
            try {
                keyValueStore.delete(key);
            } catch (Exception e) {
                log.warn("释放幂等键失败 key={} err={}", key, e.getMessage());
            }
            throw throwable;
        }
    }

    private String buildKey(ProceedingJoinPoint point, Idempotent idempotent) {
        String prefix = StringUtils.defaultIfBlank(idempotent.prefix(), "default");
        String rawKey = resolveIdemKey();
        if (StringUtils.isNotBlank(rawKey)) {
            return RedisKeys.idempotent(prefix + ":" + rawKey);
        }
        if (!idempotent.fallbackDigest()) {
            return null;
        }
        MethodSignature signature = (MethodSignature) point.getSignature();
        String args = Arrays.stream(point.getArgs())
                .filter(this::isLoggable)
                .map(JsonUtils::toJson)
                .filter(Objects::nonNull)
                .collect(Collectors.joining(","));
        Long userId = SecurityUtils.getUserIdOrNull();
        String digest = Integer.toHexString((signature.toLongString() + "|" + args).hashCode());
        return RedisKeys.idempotent(prefix + ":" + userId + ":" + digest);
    }

    private String resolveIdemKey() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return null;
        }
        HttpServletRequest request = attributes.getRequest();
        String header = request.getHeader(SecurityConstants.IDEMPOTENT_HEADER);
        return StringUtils.isNotBlank(header) ? header.trim() : null;
    }

    private boolean isLoggable(Object arg) {
        return !(arg instanceof MultipartFile)
                && !(arg instanceof jakarta.servlet.ServletRequest)
                && !(arg instanceof jakarta.servlet.ServletResponse);
    }
}
