package com.jubensha.store.member.dto;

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
 * 会员分页查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MemberQueryDTO extends PageQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    private String keyword;
    private Long levelId;
    private Integer status;
}
