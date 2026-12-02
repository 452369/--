package com.jubensha.store.order.service.settlement;

import com.jubensha.store.common.util.JsonUtils;
import com.jubensha.store.common.util.MoneyUtils;
import com.jubensha.store.marketing.entity.Coupon;
import com.jubensha.store.marketing.entity.MemberCoupon;
import com.jubensha.store.marketing.enums.CouponScopeType;
import com.jubensha.store.marketing.enums.CouponType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 优惠券策略。
 *
 * <p>核销校验（对应需求「优惠券核销必须校验归属、有效期、门槛、适用范围、是否已使用」）：</p>
 * <ol>
 *   <li>归属：券必须属于当前用户</li>
 *   <li>状态：必须为 UNUSED</li>
 *   <li>有效期：expire_at 必须晚于当前时间</li>
 *   <li>门槛：订单原价 &gt;= threshold_amount</li>
 *   <li>适用范围：scope_type=SCRIPT 时校验剧本 ID，=CATEGORY 时校验题材</li>
 *   <li>叠加：stackable=0 时不与等级折扣叠加，自动取更优的一方</li>
 * </ol>
 */
@Component
public class CouponStrategy implements PromotionStrategy {

    @Override
    public String name() {
        return "优惠券";
    }

    @Override
    public int order() {
        return 20;
    }

    @Override
    public void apply(SettlementContext context) {
        // 试算全部候选券，供前端展示「可用/不可用及原因」
        evaluateCandidates(context);

        MemberCoupon memberCoupon = context.getMemberCoupon();
        Coupon coupon = context.getCoupon();
        if (memberCoupon == null || coupon == null) {
            return;
        }

        String rejectReason = validate(context, memberCoupon, coupon);
        if (rejectReason != null) {
            context.setCouponRejectedReason(rejectReason);
            context.addItem("优惠券", "BASE", MoneyUtils.ZERO, "已放弃：" + rejectReason);
            return;
        }

        BigDecimal discount = calculate(context, coupon);
        boolean stackable = coupon.getStackable() == null || coupon.getStackable() == 1;

        if (!stackable && MoneyUtils.isPositive(context.getLevelDiscount())) {
            // 不可叠加：取更优的一方
            if (discount.compareTo(context.getLevelDiscount()) > 0) {
                context.addItem("等级折扣放弃", "DISCOUNT", context.getLevelDiscount(),
                        "「" + coupon.getName() + "」不可与等级折扣叠加，已自动选择更优惠的券");
                context.setLevelDiscount(MoneyUtils.ZERO);
                context.setCouponAmount(discount);
            } else {
                context.setCouponAmount(MoneyUtils.ZERO);
                context.addItem("优惠券放弃", "BASE", MoneyUtils.ZERO,
                        "等级折扣更优惠，本单未使用「" + coupon.getName() + "」");
                return;
            }
        } else {
            context.setCouponAmount(discount);
        }

        context.setCouponName(coupon.getName());
        context.addItem(coupon.getName(), "COUPON", discount.negate(),
                "满 " + MoneyUtils.scale(coupon.getThresholdAmount()).toPlainString() + " 可用");
    }

    /** 校验券可用性，返回 null 表示可用 */
    public String validate(SettlementContext context, MemberCoupon memberCoupon, Coupon coupon) {
        if (!memberCoupon.getStatus().usable()) {
            return "优惠券状态为「" + memberCoupon.getStatus().getLabel() + "」";
        }
        if (memberCoupon.getExpireAt() != null && memberCoupon.getExpireAt().isBefore(LocalDateTime.now())) {
            return "优惠券已于 " + memberCoupon.getExpireAt().toLocalDate() + " 过期";
        }
        if (context.getUserId() != null && !context.getUserId().equals(memberCoupon.getUserId())) {
            return "优惠券不属于当前用户";
        }
        if (coupon.getThresholdAmount() != null
                && context.getTotalAmount().compareTo(coupon.getThresholdAmount()) < 0) {
            return "订单金额未达到 " + MoneyUtils.scale(coupon.getThresholdAmount()).toPlainString() + " 元门槛";
        }
        CouponScopeType scopeType = coupon.getScopeType();
        if (scopeType == CouponScopeType.SCRIPT) {
            List<String> ids = JsonUtils.parseStringList(coupon.getScopeIds());
            if (context.getScriptId() == null || !ids.contains(String.valueOf(context.getScriptId()))) {
                return "该券不适用于当前剧本";
            }
        } else if (scopeType == CouponScopeType.CATEGORY) {
            List<String> ids = JsonUtils.parseStringList(coupon.getScopeIds());
            if (context.getScriptCategory() == null || !ids.contains(context.getScriptCategory())) {
                return "该券不适用于当前剧本题材";
            }
        }
        return null;
    }

    /** 按券类型计算优惠金额 */
    public BigDecimal calculate(SettlementContext context, Coupon coupon) {
        CouponType type = coupon.getCouponType();
        if (type != null && type.percentage()) {
            BigDecimal discount = MoneyUtils.multiply(context.discountBase(),
                    BigDecimal.ONE.subtract(coupon.getDiscountRate()));
            if (coupon.getMaxDiscount() != null && MoneyUtils.isPositive(coupon.getMaxDiscount())) {
                discount = MoneyUtils.min(discount, coupon.getMaxDiscount());
            }
            return MoneyUtils.min(discount, context.discountBase());
        }
        BigDecimal face = MoneyUtils.nullToZero(coupon.getFaceValue());
        return MoneyUtils.min(face, context.discountBase());
    }

    private void evaluateCandidates(SettlementContext context) {
        List<MemberCoupon> candidates = context.getCandidateCoupons();
        List<Coupon> templates = context.getCandidateCouponTemplates();
        if (candidates == null || candidates.isEmpty()) {
            return;
        }
        Map<Long, Coupon> templateMap = (templates == null ? List.<Coupon>of() : templates).stream()
                .collect(Collectors.toMap(Coupon::getId, Function.identity(), (a, b) -> a));
        for (MemberCoupon mc : candidates) {
            Coupon template = templateMap.get(mc.getCouponId());
            var vo = new com.jubensha.store.marketing.vo.MemberCouponVO();
            vo.setId(mc.getId());
            vo.setCouponId(mc.getCouponId());
            vo.setCouponNo(mc.getCouponNo());
            vo.setStatus(mc.getStatus().getCode());
            vo.setStatusLabel(mc.getStatus().getLabel());
            vo.setExpireAt(mc.getExpireAt());
            vo.setReceivedAt(mc.getReceivedAt());
            if (template != null) {
                String reason = validate(context, mc, template);
                vo.setName(template.getName());
                vo.setCouponType(template.getCouponType().getCode());
                vo.setCouponTypeLabel(template.getCouponType().getLabel());
                vo.setFaceValue(template.getFaceValue());
                vo.setDiscountRate(template.getDiscountRate());
                vo.setThresholdAmount(template.getThresholdAmount());
                vo.setMaxDiscount(template.getMaxDiscount());
                vo.setScopeType(template.getScopeType().getCode());
                vo.setScopeIds(JsonUtils.parseStringList(template.getScopeIds()));
                vo.setStackable(template.getStackable());
                vo.setDescription(template.getDescription());
                vo.setUsable(reason == null);
                vo.setUnusableReason(reason);
                if (reason == null) {
                    BigDecimal amount = calculate(context, template);
                    vo.setDescription(template.getDescription() == null
                            ? "预计优惠 " + amount.setScale(2, RoundingMode.HALF_UP).toPlainString() + " 元"
                            : template.getDescription());
                }
            }
            context.getAvailableCoupons().add(vo);
        }
    }
}
