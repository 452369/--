package com.jubensha.store.order;

import com.jubensha.store.marketing.entity.Coupon;
import com.jubensha.store.marketing.entity.MemberCoupon;
import com.jubensha.store.marketing.enums.CouponScopeType;
import com.jubensha.store.marketing.enums.CouponType;
import com.jubensha.store.marketing.enums.MemberCouponStatus;
import com.jubensha.store.member.entity.Member;
import com.jubensha.store.member.entity.MemberLevel;
import com.jubensha.store.order.service.settlement.CouponStrategy;
import com.jubensha.store.order.service.settlement.MemberLevelDiscountStrategy;
import com.jubensha.store.order.service.settlement.PointsDeductionStrategy;
import com.jubensha.store.order.service.settlement.SettlementContext;
import com.jubensha.store.order.service.settlement.SettlementEngine;
import com.jubensha.store.order.vo.SettlementVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 订单结算引擎单测：会员折扣、优惠券（叠加/门槛/适用范围）、积分抵扣上限。
 *
 * <p>结算引擎不依赖 Spring 与数据库，因此可以直接构造上下文进行纯计算断言。</p>
 */
@DisplayName("订单结算引擎")
class SettlementEngineTest {

    private SettlementEngine engine() {
        return new SettlementEngine(List.of(
                new MemberLevelDiscountStrategy(),
                new CouponStrategy(),
                new PointsDeductionStrategy()));
    }

    private SettlementContext context(int players, BigDecimal unitPrice) {
        SettlementContext ctx = new SettlementContext();
        ctx.setUserId(100L);
        ctx.setScriptId(1L);
        ctx.setScriptName("年轮");
        ctx.setScriptCategory("EMOTION");
        ctx.setPlayerCount(players);
        ctx.setUnitPrice(unitPrice);
        return ctx;
    }

    private MemberLevel level(String name, String rate) {
        MemberLevel level = new MemberLevel();
        level.setId(2L);
        level.setName(name);
        level.setDiscountRate(new BigDecimal(rate));
        level.setPointsRate(BigDecimal.ONE);
        return level;
    }

    private Member member(int points) {
        Member member = new Member();
        member.setId(9L);
        member.setUserId(100L);
        member.setPoints(points);
        return member;
    }

    private MemberCoupon memberCoupon(long couponId, MemberCouponStatus status, LocalDateTime expireAt) {
        MemberCoupon mc = new MemberCoupon();
        mc.setId(couponId);
        mc.setCouponId(couponId);
        mc.setUserId(100L);
        mc.setStatus(status);
        mc.setExpireAt(expireAt);
        return mc;
    }

    private Coupon coupon(CouponType type, String faceValue, String threshold, String discountRate,
                          Integer stackable, CouponScopeType scopeType, String scopeIds) {
        Coupon coupon = new Coupon();
        coupon.setId(1L);
        coupon.setName("测试券");
        coupon.setCouponType(type);
        coupon.setFaceValue(new BigDecimal(faceValue));
        coupon.setThresholdAmount(new BigDecimal(threshold));
        coupon.setDiscountRate(new BigDecimal(discountRate));
        coupon.setStackable(stackable);
        coupon.setScopeType(scopeType == null ? CouponScopeType.ALL : scopeType);
        coupon.setScopeIds(scopeIds);
        return coupon;
    }

    @Test
    @DisplayName("无会员：原价即应付")
    void withoutMember() {
        SettlementVO vo = engine().settle(context(6, new BigDecimal("168.00")));
        assertThat(vo.getTotalAmount()).isEqualByComparingTo("1008.00");
        assertThat(vo.getPromotionAmount()).isEqualByComparingTo("0.00");
        assertThat(vo.getPayAmount()).isEqualByComparingTo("1008.00");
        assertThat(vo.getDiscountRate()).isEqualByComparingTo("1");
    }

    @Test
    @DisplayName("黄金会员 9 折：优惠 100.80，应付 907.20")
    void memberLevelDiscount() {
        SettlementContext ctx = context(6, new BigDecimal("168.00"));
        ctx.setLevel(level("黄金会员", "0.90"));
        ctx.setMember(member(0));
        SettlementVO vo = engine().settle(ctx);
        assertThat(vo.getLevelDiscount()).isEqualByComparingTo("100.80");
        assertThat(vo.getPayAmount()).isEqualByComparingTo("907.20");
        assertThat(vo.getItems()).anyMatch(item -> "DISCOUNT".equals(item.getType())
                && item.getDescription().contains("黄金会员"));
    }

    @Test
    @DisplayName("券与折扣可叠加：先打折再用券")
    void couponStackable() {
        SettlementContext ctx = context(6, new BigDecimal("168.00"));
        ctx.setLevel(level("黄金会员", "0.90"));
        ctx.setMember(member(0));
        ctx.setMemberCouponId(1L);
        ctx.setMemberCoupon(memberCoupon(1L, MemberCouponStatus.UNUSED, LocalDateTime.now().plusDays(10)));
        ctx.setCoupon(coupon(CouponType.FULL_REDUCE, "30.00", "198.00", "1.00", 1, CouponScopeType.ALL, null));

        SettlementVO vo = engine().settle(ctx);
        assertThat(vo.getLevelDiscount()).isEqualByComparingTo("100.80");
        assertThat(vo.getCouponAmount()).isEqualByComparingTo("30.00");
        assertThat(vo.getPayAmount()).isEqualByComparingTo("877.20");
    }

    @Test
    @DisplayName("券不可叠加时自动取更优的一方（券更优则放弃折扣）")
    void couponNotStackableTakesBest() {
        SettlementContext ctx = context(6, new BigDecimal("168.00"));
        ctx.setLevel(level("普通会员", "0.95"));
        ctx.setMember(member(0));
        ctx.setMemberCouponId(1L);
        ctx.setMemberCoupon(memberCoupon(1L, MemberCouponStatus.UNUSED, LocalDateTime.now().plusDays(10)));
        // 折扣仅 50.40，券 200 更优
        ctx.setCoupon(coupon(CouponType.FULL_REDUCE, "200.00", "0.00", "1.00", 0, CouponScopeType.ALL, null));

        SettlementVO vo = engine().settle(ctx);
        assertThat(vo.getLevelDiscount()).isEqualByComparingTo("0.00");
        assertThat(vo.getCouponAmount()).isEqualByComparingTo("200.00");
    }

    @Test
    @DisplayName("未达门槛的券不可用，并给出原因")
    void couponThresholdRejected() {
        // 1 人 × 128 = 128 元，未达到 198 元门槛
        SettlementContext ctx = context(1, new BigDecimal("128.00"));
        ctx.setMember(member(0));
        ctx.setMemberCouponId(1L);
        ctx.setMemberCoupon(memberCoupon(1L, MemberCouponStatus.UNUSED, LocalDateTime.now().plusDays(10)));
        ctx.setCoupon(coupon(CouponType.FULL_REDUCE, "30.00", "198.00", "1.00", 1, CouponScopeType.ALL, null));

        engine().settle(ctx);
        assertThat(ctx.getCouponRejectedReason()).contains("门槛");
        assertThat(ctx.getCouponAmount()).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("已使用的券不可用")
    void couponAlreadyUsed() {
        SettlementContext ctx = context(6, new BigDecimal("168.00"));
        ctx.setMember(member(0));
        ctx.setMemberCouponId(1L);
        ctx.setMemberCoupon(memberCoupon(1L, MemberCouponStatus.USED, LocalDateTime.now().plusDays(10)));
        ctx.setCoupon(coupon(CouponType.FULL_REDUCE, "30.00", "0.00", "1.00", 1, CouponScopeType.ALL, null));

        engine().settle(ctx);
        assertThat(ctx.getCouponRejectedReason()).contains("已使用");
    }

    @Test
    @DisplayName("指定题材的券：不匹配题材时不可用")
    void couponScopeRejected() {
        SettlementContext ctx = context(6, new BigDecimal("168.00"));
        ctx.setMember(member(0));
        ctx.setMemberCouponId(1L);
        ctx.setMemberCoupon(memberCoupon(1L, MemberCouponStatus.UNUSED, LocalDateTime.now().plusDays(10)));
        ctx.setCoupon(coupon(CouponType.DISCOUNT, "0.00", "100.00", "0.90", 1,
                CouponScopeType.CATEGORY, "REASONING,MECHANISM"));

        engine().settle(ctx);
        assertThat(ctx.getCouponRejectedReason()).contains("题材");
    }

    @Test
    @DisplayName("积分抵扣：最多抵扣券后金额的 50%，且取整到百位")
    void pointsDeduction() {
        SettlementContext ctx = context(6, new BigDecimal("168.00"));
        ctx.setLevel(level("普通会员", "1.00"));
        ctx.setMember(member(100000));
        ctx.setRequestPoints(100000);

        SettlementVO vo = engine().settle(ctx);
        // 券后 1008，50% = 504 元 = 50400 积分
        assertThat(vo.getPointsUsed()).isEqualTo(50400);
        assertThat(vo.getPointsDeduct()).isEqualByComparingTo("504.00");
        assertThat(vo.getPayAmount()).isEqualByComparingTo("504.00");
        assertThat(vo.getPointsMaxUsable()).isEqualTo(50400);
    }

    @Test
    @DisplayName("积分不足时按可用积分抵扣")
    void pointsNotEnough() {
        SettlementContext ctx = context(6, new BigDecimal("168.00"));
        ctx.setMember(member(650));
        ctx.setRequestPoints(100000);

        SettlementVO vo = engine().settle(ctx);
        assertThat(vo.getPointsUsed()).isEqualTo(600);
        assertThat(vo.getPointsDeduct()).isEqualByComparingTo("6.00");
    }

    @Test
    @DisplayName("多优惠叠加后应付不低于 0.01")
    void payAmountFloor() {
        SettlementContext ctx = context(1, new BigDecimal("100.00"));
        ctx.setLevel(level("钻石会员", "0.85"));
        ctx.setMember(member(100000));
        ctx.setMemberCouponId(1L);
        ctx.setMemberCoupon(memberCoupon(1L, MemberCouponStatus.UNUSED, LocalDateTime.now().plusDays(10)));
        ctx.setCoupon(coupon(CouponType.FULL_REDUCE, "1000.00", "0.00", "1.00", 1, CouponScopeType.ALL, null));
        ctx.setRequestPoints(100000);

        SettlementVO vo = engine().settle(ctx);
        assertThat(vo.getPayAmount()).isGreaterThanOrEqualTo(new BigDecimal("0.01"));
    }

    @Test
    @DisplayName("候选模板按 couponId 配对，不依赖 selectBatchIds 返回顺序")
    void candidateCouponTemplatesMatchedById() {
        SettlementContext ctx = context(6, new BigDecimal("168.00"));
        ctx.setMember(member(0));

        MemberCoupon mc10 = memberCoupon(101L, MemberCouponStatus.UNUSED, LocalDateTime.now().plusDays(10));
        mc10.setCouponId(10L);
        MemberCoupon mc20 = memberCoupon(102L, MemberCouponStatus.UNUSED, LocalDateTime.now().plusDays(10));
        mc20.setCouponId(20L);

        Coupon coupon10 = coupon(CouponType.FULL_REDUCE, "10.00", "0.00", "1.00", 1,
                CouponScopeType.ALL, null);
        coupon10.setId(10L);
        coupon10.setName("十元券");
        Coupon coupon20 = coupon(CouponType.FULL_REDUCE, "20.00", "0.00", "1.00", 1,
                CouponScopeType.ALL, null);
        coupon20.setId(20L);
        coupon20.setName("二十元券");

        ctx.setCandidateCoupons(List.of(mc10, mc20));
        // 故意倒序返回模板，模拟 SELECT ... IN (...) 的无序结果
        ctx.setCandidateCouponTemplates(List.of(coupon20, coupon10));

        engine().settle(ctx);

        assertThat(ctx.getAvailableCoupons()).hasSize(2);
        assertThat(ctx.getAvailableCoupons())
                .filteredOn(vo -> vo.getCouponId() == 10L)
                .singleElement().extracting("name").isEqualTo("十元券");
        assertThat(ctx.getAvailableCoupons())
                .filteredOn(vo -> vo.getCouponId() == 20L)
                .singleElement().extracting("name").isEqualTo("二十元券");
    }

    @Test
    @DisplayName("结算明细可解释：包含原价、折扣、券、积分四条记录")
    void settlementItemsExplainable() {
        SettlementContext ctx = context(6, new BigDecimal("168.00"));
        ctx.setLevel(level("黄金会员", "0.90"));
        ctx.setMember(member(10000));
        ctx.setRequestPoints(10000);
        ctx.setMemberCouponId(1L);
        ctx.setMemberCoupon(memberCoupon(1L, MemberCouponStatus.UNUSED, LocalDateTime.now().plusDays(10)));
        ctx.setCoupon(coupon(CouponType.FULL_REDUCE, "30.00", "198.00", "1.00", 1, CouponScopeType.ALL, null));

        SettlementVO vo = engine().settle(ctx);
        assertThat(vo.getItems()).extracting("type")
                .contains("BASE", "DISCOUNT", "COUPON", "POINTS");
    }
}
