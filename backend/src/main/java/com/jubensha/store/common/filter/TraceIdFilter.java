package com.jubensha.store.common.filter;

import com.jubensha.store.common.constant.SecurityConstants;
import com.jubensha.store.common.util.TraceIdUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 链路追踪过滤器：为每个请求生成/透传 traceId，写入 MDC 与响应头。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String traceId = request.getHeader(SecurityConstants.TRACE_HEADER);
        if (traceId == null || traceId.isBlank()) {
            traceId = TraceIdUtils.generate();
        }
        TraceIdUtils.setTraceId(traceId);
        response.setHeader(SecurityConstants.TRACE_HEADER, traceId);
        try {
            chain.doFilter(request, response);
        } finally {
            TraceIdUtils.clear();
        }
    }
}
