package com.jubensha.store.group.dto;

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
 * 拼局分页查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class GroupQueryDTO extends PageQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    private String status;
    private Long scriptId;
    private LocalDate date;
    /** 只看我参与的拼局 */
    private Boolean mine;
    private String keyword;
}
