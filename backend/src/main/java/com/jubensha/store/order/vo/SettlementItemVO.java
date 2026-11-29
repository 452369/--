package com.jubensha.store.order.vo;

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
 * 结算单项（前端展示优惠来源）
 */
@Data
public class SettlementItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 项目名称，如「会员等级折扣」 */
    private String name;
    /** 项目类型 BASE/DISCOUNT/COUPON/POINTS */
    private String type;
    private BigDecimal amount;
    private String description;
}
