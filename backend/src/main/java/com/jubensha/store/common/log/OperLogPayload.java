package com.jubensha.store.common.log;

import lombok.Builder;
import lombok.Data;

/**
 * 操作日志载体。common 模块只定义契约，具体落库由 system 模块实现。
 */
@Data
@Builder
public class OperLogPayload {

    private String traceId;
    private Long userId;
    private String username;
    private String module;
    private String operation;
    private String method;
    private String requestUri;
    private String httpMethod;
    private String params;
    private Integer resultCode;
    private Long durationMs;
    private Boolean success;
    private String errorMsg;
    private String ip;
}
