package com.jubensha.store.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.result.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 认证/鉴权失败时返回统一 JSON，避免 Spring Security 默认跳转 HTML 登录页。
 */
public final class JsonAuthHandlers {

    private JsonAuthHandlers() {
    }

    private static void write(HttpServletResponse response, ObjectMapper mapper, ErrorCode errorCode, int httpStatus)
            throws IOException {
        response.setStatus(httpStatus);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(mapper.writeValueAsString(Result.error(errorCode)));
    }

    @Component
    @RequiredArgsConstructor
    public static class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

        private final ObjectMapper objectMapper;

        @Override
        public void commence(HttpServletRequest request, HttpServletResponse response,
                             AuthenticationException authException) throws IOException {
            write(response, objectMapper, ErrorCode.UNAUTHORIZED, HttpServletResponse.SC_UNAUTHORIZED);
        }
    }

    @Component
    @RequiredArgsConstructor
    public static class RestAccessDeniedHandler implements AccessDeniedHandler {

        private final ObjectMapper objectMapper;

        @Override
        public void handle(HttpServletRequest request, HttpServletResponse response,
                           AccessDeniedException accessDeniedException) throws IOException {
            write(response, objectMapper, ErrorCode.FORBIDDEN, HttpServletResponse.SC_FORBIDDEN);
        }
    }
}
