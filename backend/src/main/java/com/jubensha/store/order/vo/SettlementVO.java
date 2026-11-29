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
import com.jubensha.store.marketing.vo.MemberCouponVO;

/**
 * 结算明细（可解释的定价过程）
 */
@Data
public class SettlementVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private BigDecimal totalAmount;
    private BigDecimal levelDiscount;
    private BigDecimal couponAmount;
    private BigDecimal pointsDeduct;
    private BigDecimal promotionAmount;
    private BigDecimal payAmount;
    private String memberLevelName;
    private BigDecimal discountRate;
    private Long memberCouponId;
    private String couponName;
    private Integer pointsUsed;
    private Integer pointsAvailable;
    private Integer pointsMaxUsable;
    private List<SettlementItemVO> items;
    private List<MemberCouponVO> availableCoupons;
}
