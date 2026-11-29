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
 * 站内消息
 */
@Data
public class MessageVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String msgType;
    private String msgTypeLabel;
    private String title;
    private String content;
    private Long bizId;
    private Integer readFlag;
    private LocalDateTime createdAt;
}
