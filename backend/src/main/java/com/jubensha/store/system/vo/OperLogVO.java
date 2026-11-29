package com.jubensha.store.system.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.Map;

/**
 * 操作日志
 */
@Data
public class OperLogVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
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
    private LocalDateTime createdAt;
}
