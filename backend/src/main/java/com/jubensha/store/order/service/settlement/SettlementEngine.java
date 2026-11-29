package com.jubensha.store.order.service.settlement;

import com.jubensha.store.common.util.MoneyUtils;
import com.jubensha.store.member.entity.MemberLevel;
import com.jubensha.store.order.vo.SettlementVO;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

/**
 * 结算引擎：按策略顺序串行计算订单优惠，产出可解释的结算明细。
 *
 * <p>引擎本身不访问数据库，所有外部数据由 {@link SettlementContext} 提供，因此可以脱离
 * Spring 与 DB 进行单元测试。</p>
 */
@Component
public class SettlementEngine {

    private final List<PromotionStrategy> strategies;

    public SettlementEngine(List<PromotionStrategy> strategies) {
        this.strategies = strategies.stream().sorted(Comparator.comparingInt(PromotionStrategy::order)).toList();
    }

    /**
     * 执行结算。
     *
     * @param context 已装载剧本、会员、券等数据的上下文
     * @return 结算结果 VO
     */
    public SettlementVO settle(SettlementContext context) {
        init(context);
        for (PromotionStrategy strategy : strategies) {
            strategy.apply(context);
        }
        return toVo(context);
    }

    /** 初始化原价等基础数据 */
    private void init(SettlementContext context) {
        BigDecimal total = MoneyUtils.multiply(context.getUnitPrice(), context.getPlayerCount());
        context.setTotalAmount(total);
        context.addItem("剧本原价", "BASE", total,
                context.getScriptName() + " × " + context.getPlayerCount() + " 人");
    }

    private SettlementVO toVo(SettlementContext context) {
        SettlementVO vo = new SettlementVO();
        vo.setTotalAmount(MoneyUtils.scale(context.getTotalAmount()));
        vo.setLevelDiscount(MoneyUtils.scale(context.getLevelDiscount()));
        vo.setCouponAmount(MoneyUtils.scale(context.getCouponAmount()));
        vo.setPointsDeduct(MoneyUtils.scale(context.getPointsDeduct()));
        vo.setPromotionAmount(context.promotionAmount());
        vo.setPayAmount(context.payAmount());
        vo.setMemberCouponId(context.getMemberCouponId());
        vo.setCouponName(context.getCouponName());
        vo.setPointsUsed(context.getPointsUsed());
        vo.setPointsAvailable(context.getMember() == null ? 0 : context.getMember().getPoints());
        vo.setItems(context.getItems());
        vo.setAvailableCoupons(context.getAvailableCoupons());

        MemberLevel level = context.getLevel();
        if (level != null) {
            vo.setMemberLevelName(level.getName());
            vo.setDiscountRate(level.getDiscountRate());
        } else {
            vo.setDiscountRate(BigDecimal.ONE);
        }

        BigDecimal base = context.couponBase();
        int available = context.getMember() == null || context.getMember().getPoints() == null
                ? 0 : context.getMember().getPoints();
        vo.setPointsMaxUsable(new PointsDeductionStrategy().maxUsablePoints(base, available));
        return vo;
    }
}
