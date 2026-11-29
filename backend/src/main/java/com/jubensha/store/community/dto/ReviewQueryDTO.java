package com.jubensha.store.community.dto;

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
 * 评价分页查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ReviewQueryDTO extends PageQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long scriptId;
    private Long dmId;
    private Long userId;
    private String status;
    private Boolean onlySpoiler;
    private Boolean mine;
}
