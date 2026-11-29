package com.jubensha.store.order.service.settlement;

import com.jubensha.store.common.util.MoneyUtils;
import com.jubensha.store.member.entity.MemberLevel;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 会员等级折扣策略。
 *
 * <p>折扣率来自会员等级表（1.00 表示不打折）。折扣基于订单原价计算。</p>
 */
@Component
public class MemberLevelDiscountStrategy implements PromotionStrategy {

    @Override
    public String name() {
        return "会员等级折扣";
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void apply(SettlementContext context) {
        MemberLevel level = context.getLevel();
        if (level == null || level.getDiscountRate() == null) {
            context.addItem(name(), "BASE", MoneyUtils.ZERO, "非会员或未配置等级折扣");
            return;
        }
        BigDecimal rate = level.getDiscountRate();
        if (rate.compareTo(BigDecimal.ONE) >= 0) {
            context.addItem(name(), "BASE", MoneyUtils.ZERO,
                    level.getName() + " · 无折扣");
            return;
        }
        BigDecimal discount = MoneyUtils.notNegative(
                MoneyUtils.multiply(context.getTotalAmount(), BigDecimal.ONE.subtract(rate)));
        context.setLevelDiscount(discount);
        context.addItem(name(), "DISCOUNT", discount.negate(),
                level.getName() + " 享 " + rate.multiply(new BigDecimal("10")).stripTrailingZeros().toPlainString() + " 折");
    }
}
