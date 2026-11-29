package com.jubensha.store.order.service.settlement;

import com.jubensha.store.marketing.entity.Coupon;
import com.jubensha.store.marketing.entity.MemberCoupon;
import com.jubensha.store.marketing.vo.MemberCouponVO;
import com.jubensha.store.member.entity.Member;
import com.jubensha.store.member.entity.MemberLevel;
import com.jubensha.store.order.vo.SettlementItemVO;
import com.jubensha.store.common.util.MoneyUtils;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 结算上下文。
 *
 * <p>把「订单原价 + 会员 + 等级 + 券 + 积分」聚合为一个纯数据对象，
 * 使 {@link SettlementEngine} 与策略实现完全不依赖数据库，可直接单元测试。</p>
 *
 * <p>定价口径（详见 README「统计口径」）：</p>
 * <ol>
 *   <li>totalAmount = 单价 × 人数（原价）</li>
 *   <li>会员等级折扣基于原价计算</li>
 *   <li>优惠券门槛按「原价」判定，优惠金额基于「折后价」计算</li>
 *   <li>券与等级折扣不可叠加时，取优惠更大的一方，另一方记入明细说明</li>
 *   <li>积分抵扣基于「券后价」，最多抵扣该金额的 50%</li>
 *   <li>payAmount = max(原价 - 全部优惠, 0.01)</li>
 * </ol>
 */
@Data
public class SettlementContext {

    // ---------------- 输入 ----------------
    private Long userId;
    private Long memberId;
    private Long scriptId;
    private String scriptCategory;
    private String scriptName;
    private int playerCount;
    private BigDecimal unitPrice;

    /** 用户显式选择的券 */
    private Long memberCouponId;
    /** 用户希望使用的积分 */
    private Integer requestPoints;

    // ---------------- 会员域 ----------------
    private Member member;
    private MemberLevel level;
    private MemberCoupon memberCoupon;
    private Coupon coupon;
    /** 用户所有可用券（试算时批量校验，用于前端「换一张券」） */
    private List<MemberCoupon> candidateCoupons = new ArrayList<>();
    private List<Coupon> candidateCouponTemplates = new ArrayList<>();

    // ---------------- 运行态 ----------------
    private BigDecimal totalAmount = MoneyUtils.ZERO;
    private BigDecimal levelDiscount = MoneyUtils.ZERO;
    private BigDecimal couponAmount = MoneyUtils.ZERO;
    private BigDecimal pointsDeduct = MoneyUtils.ZERO;
    private Integer pointsUsed = 0;

    private String couponName;

    /** 券被拒绝的原因（下单时若用户显式选了券则直接报错） */
    private String couponRejectedReason;

    private final List<SettlementItemVO> items = new ArrayList<>();
    private final List<MemberCouponVO> availableCoupons = new ArrayList<>();

    /** 等级折扣后的金额，作为券的计算基数 */
    public BigDecimal discountBase() {
        return MoneyUtils.notNegative(MoneyUtils.subtract(totalAmount, levelDiscount));
    }

    /** 券后的金额，作为积分抵扣的计算基数 */
    public BigDecimal couponBase() {
        return MoneyUtils.notNegative(MoneyUtils.subtract(discountBase(), couponAmount));
    }

    public BigDecimal promotionAmount() {
        return MoneyUtils.add(levelDiscount, couponAmount, pointsDeduct);
    }

    public BigDecimal payAmount() {
        BigDecimal payable = MoneyUtils.subtract(totalAmount, promotionAmount());
        return payable.compareTo(new BigDecimal("0.01")) < 0 ? new BigDecimal("0.01") : payable;
    }

    public void addItem(String name, String type, BigDecimal amount, String description) {
        SettlementItemVO item = new SettlementItemVO();
        item.setName(name);
        item.setType(type);
        item.setAmount(MoneyUtils.scale(amount));
        item.setDescription(description);
        items.add(item);
    }

    public int points(int value) {
        return Math.max(value, 0);
    }
}
