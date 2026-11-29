package com.jubensha.store.member.vo;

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
 * 会员等级
 */
@Data
public class MemberLevelVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String code;
    private String name;
    private Integer levelOrder;
    private BigDecimal discountRate;
    private BigDecimal upgradeAmount;
    private BigDecimal pointsRate;
    private String icon;
    private String benefits;
    private Long memberCount;
}
