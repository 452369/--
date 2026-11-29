package com.jubensha.store.order.service.settlement;

import com.jubensha.store.common.util.MoneyUtils;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 积分抵扣策略。
 *
 * <p>规则：100 积分 = 1 元，最多抵扣「券后金额」的 50%，且不超过会员可用积分。</p>
 */
@Component
public class PointsDeductionStrategy implements PromotionStrategy {

    /** 积分兑换比例：多少积分抵扣 1 元 */
    public static final BigDecimal POINTS_PER_YUAN = new BigDecimal("100");
    /** 最高抵扣比例 */
    public static final BigDecimal MAX_DEDUCT_RATE = new BigDecimal("0.50");

    @Override
    public String name() {
        return "积分抵扣";
    }

    @Override
    public int order() {
        return 30;
    }

    @Override
    public void apply(SettlementContext context) {
        int requested = context.getRequestPoints() == null ? 0 : context.getRequestPoints();
        int available = context.getMember() == null || context.getMember().getPoints() == null
                ? 0 : context.getMember().getPoints();
        if (requested <= 0 || available <= 0) {
            return;
        }
        BigDecimal base = context.couponBase();
        BigDecimal maxAmount = MoneyUtils.multiply(base, MAX_DEDUCT_RATE);
        // 上限换算成积分并向下取整到百位，避免出现 0.43 积分这类无意义值
        int amountLimitPoints = maxAmount.multiply(POINTS_PER_YUAN)
                .setScale(0, RoundingMode.DOWN).intValue();
        int usable = Math.min(Math.min(requested, available), amountLimitPoints);
        usable = usable / 100 * 100;
        if (usable <= 0) {
            context.addItem(name(), "BASE", MoneyUtils.ZERO, "本单可抵扣积分为 0");
            return;
        }
        BigDecimal deduct = MoneyUtils.min(
                new BigDecimal(usable).divide(POINTS_PER_YUAN, 2, RoundingMode.HALF_UP), base);
        context.setPointsUsed(usable);
        context.setPointsDeduct(deduct);
        context.addItem(name(), "POINTS", deduct.negate(),
                "使用 " + usable + " 积分抵扣 " + deduct.toPlainString() + " 元");
    }

    /** 供前端滑块使用：本单最多可用多少积分 */
    public int maxUsablePoints(BigDecimal couponBase, int availablePoints) {
        BigDecimal maxAmount = MoneyUtils.multiply(couponBase, MAX_DEDUCT_RATE);
        int byAmount = maxAmount.multiply(POINTS_PER_YUAN).setScale(0, RoundingMode.DOWN).intValue();
        int usable = Math.min(byAmount, availablePoints);
        return usable / 100 * 100;
    }
}
