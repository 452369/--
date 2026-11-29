package com.jubensha.store.session.vo;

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
import com.jubensha.store.order.vo.OrderVO;

/**
 * 场次详情
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SessionDetailVO extends SessionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<OrderVO> orders;
    private List<String> playerNames;
    private Integer orderCount;
    private BigDecimal refundAmount;
}
