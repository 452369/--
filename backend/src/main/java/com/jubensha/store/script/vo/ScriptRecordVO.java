package com.jubensha.store.script.vo;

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
 * 剧本状态/维修记录
 */
@Data
public class ScriptRecordVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long scriptId;
    private String recordType;
    private String recordTypeLabel;
    private String beforeStatus;
    private String afterStatus;
    private Integer damageLevel;
    private Integer quantity;
    private BigDecimal cost;
    private String description;
    private List<String> images;
    private String handlerName;
    private LocalDateTime createdAt;
}
