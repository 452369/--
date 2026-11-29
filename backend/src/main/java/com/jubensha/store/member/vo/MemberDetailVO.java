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
 * 会员详情
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MemberDetailVO extends MemberVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<BalanceFlowVO> recentBalanceFlows;
    private List<PointsFlowVO> recentPointsFlows;
    private Integer couponCount;
    private BigDecimal nextLevelAmount;
}
