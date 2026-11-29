package com.jubensha.store.session.dto;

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
 * 安排 DM 入参
 */
@Data
public class AssignDmDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "请选择 DM")
    private Long dmId;
    /** 是否忽略题材匹配提示（冲突不可忽略） */
    private Boolean ignoreGenreMatch;
    private String remark;
}
