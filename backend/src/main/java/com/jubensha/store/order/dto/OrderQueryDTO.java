package com.jubensha.store.order.dto;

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
 * 订单分页查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrderQueryDTO extends PageQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    private String status;
    private String orderNo;
    private Long userId;
    /** 只看我的订单 */
    private Boolean mine;
    /** 退款/售后：已退款，或存在退款金额（含部分退款） */
    private Boolean afterSale;
    private LocalDate startDate;
    private LocalDate endDate;
}
