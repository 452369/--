package com.jubensha.store.common.aspect;

import com.jubensha.store.common.annotation.OperLog;
import com.jubensha.store.common.log.OperLogPayload;
import com.jubensha.store.common.log.OperLogRecorder;
import com.jubensha.store.common.result.Result;
import com.jubensha.store.common.security.LoginUser;
import com.jubensha.store.common.security.SecurityUtils;
import com.jubensha.store.common.util.IpUtils;
import com.jubensha.store.common.util.JsonUtils;
import com.jubensha.store.common.util.TraceIdUtils;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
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

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * 操作日志切面：记录管理端关键写操作的入参、结果、耗时与 traceId。
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperLogAspect {

    private static final String SENSITIVE_PATTERN = "(?i)(\"(password|oldPassword|newPassword|token)\"\\s*:\\s*\")[^\"]*(\")";

    private final OperLogRecorder operLogRecorder;

    @Around("@annotation(operLog)")
    public Object around(ProceedingJoinPoint point, OperLog operLog) throws Throwable {
        long start = System.currentTimeMillis();
        Object result = null;
        Throwable error = null;
        try {
            result = point.proceed();
            return result;
        } catch (Throwable throwable) {
            error = throwable;
            throw throwable;
        } finally {
            try {
                record(point, operLog, result, error, System.currentTimeMillis() - start);
            } catch (Exception e) {
                log.warn("操作日志记录失败: {}", e.getMessage());
            }
        }
    }

    private void record(ProceedingJoinPoint point, OperLog operLog, Object result, Throwable error, long duration) {
        MethodSignature signature = (MethodSignature) point.getSignature();
        HttpServletRequest request = currentRequest();

        OperLogPayload.OperLogPayloadBuilder builder = OperLogPayload.builder()
                .traceId(TraceIdUtils.getTraceId())
                .module(operLog.module())
                .operation(StringUtils.defaultIfBlank(operLog.operation(), signature.getMethod().getName()))
                .method(signature.getDeclaringTypeName() + "#" + signature.getName())
                .durationMs(duration)
                .success(error == null);

        SecurityUtils.getLoginUserOptional().ifPresent((LoginUser user) -> {
            builder.userId(user.getUserId()).username(user.getUsername());
        });

        if (request != null) {
            builder.requestUri(request.getRequestURI()).httpMethod(request.getMethod()).ip(IpUtils.getClientIp(request));
        }
        if (operLog.saveParams()) {
            String params = Arrays.stream(point.getArgs())
                    .filter(this::isLoggable)
                    .map(JsonUtils::toJson)
                    .filter(StringUtils::isNotBlank)
                    .collect(Collectors.joining(","));
            builder.params(mask(params));
        }
        if (result instanceof Result<?> r) {
            builder.resultCode(r.getCode());
        }
        if (error != null) {
            builder.errorMsg(StringUtils.abbreviate(error.getMessage(), 900));
            builder.success(false);
        }
        operLogRecorder.record(builder.build());
    }

    private String mask(String params) {
        if (StringUtils.isBlank(params)) {
            return params;
        }
        return StringUtils.abbreviate(params.replaceAll(SENSITIVE_PATTERN, "$1***$3"), 1900);
    }

    private boolean isLoggable(Object arg) {
        return !(arg instanceof MultipartFile) && !(arg instanceof ServletRequest) && !(arg instanceof ServletResponse);
    }

    private HttpServletRequest currentRequest() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes == null ? null : attributes.getRequest();
    }
}
