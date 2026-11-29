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
 * 会员等级保存入参
 */
@Data
public class MemberLevelSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    @NotBlank(message = "请输入等级编码")
    private String code;
    @NotBlank(message = "请输入等级名称")
    private String name;
    private Integer levelOrder;
    @DecimalMin(value = "0.01", message = "折扣率必须大于 0") @DecimalMax(value = "1.00", message = "折扣率不能大于 1")
    private BigDecimal discountRate;
    private BigDecimal upgradeAmount;
    private BigDecimal pointsRate;
    private String icon;
    private String benefits;
}
