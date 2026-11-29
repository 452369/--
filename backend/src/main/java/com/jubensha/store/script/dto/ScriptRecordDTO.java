package com.jubensha.store.script.dto;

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
import com.jubensha.store.common.result.PageQuery;

/**
 * 剧本损坏/维修登记入参
 */
@Data
public class ScriptRecordDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "请选择记录类型")
    private String recordType;
    private Integer damageLevel;
    private Integer quantity;
    private BigDecimal cost;
    @NotBlank(message = "请填写说明")
    private String description;
    private List<String> images;
}
