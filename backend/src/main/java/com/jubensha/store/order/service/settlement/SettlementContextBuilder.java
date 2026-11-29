package com.jubensha.store.order.service.settlement;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.marketing.entity.Coupon;
import com.jubensha.store.marketing.entity.MemberCoupon;
import com.jubensha.store.marketing.mapper.CouponMapper;
import com.jubensha.store.marketing.mapper.MemberCouponMapper;
import com.jubensha.store.member.entity.Member;
import com.jubensha.store.member.entity.MemberLevel;
import com.jubensha.store.member.mapper.MemberLevelMapper;
import com.jubensha.store.member.mapper.MemberMapper;
import com.jubensha.store.script.entity.Script;
import com.jubensha.store.script.mapper.ScriptMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/**
 * 结算上下文构建器：把数据库里的剧本、会员、等级、券装载进 {@link SettlementContext}。
 *
 * <p>这样 {@link SettlementEngine} 与策略实现保持"纯计算"，可脱离 Spring 单测。</p>
 */
@Component
@RequiredArgsConstructor
public class SettlementContextBuilder {

    private final ScriptMapper scriptMapper;
    private final MemberMapper memberMapper;
    private final MemberLevelMapper memberLevelMapper;
    private final MemberCouponMapper memberCouponMapper;
    private final CouponMapper couponMapper;

    public SettlementContext build(Long userId, Long scriptId, Integer playerCount,
                                   Long memberCouponId, Integer pointsUsed, boolean withCandidates) {
        return build(userId, scriptId, playerCount, null, memberCouponId, pointsUsed, withCandidates);
    }

    /**
     * @param unitPriceOverride 拼局/整车场景使用拼局快照价，为 null 时取剧本当前价
     */
    public SettlementContext build(Long userId, Long scriptId, Integer playerCount, BigDecimal unitPriceOverride,
                                   Long memberCouponId, Integer pointsUsed, boolean withCandidates) {
        Script script = scriptMapper.selectById(scriptId);
        if (script == null) {
            throw new BizException(ErrorCode.SCRIPT_NOT_FOUND);
        }
        SettlementContext context = new SettlementContext();
        context.setUserId(userId);
        context.setScriptId(scriptId);
        context.setScriptName(script.getName());
        context.setScriptCategory(script.getCategory() == null ? null : script.getCategory().getCode());
        context.setPlayerCount(playerCount == null || playerCount < 1 ? 1 : playerCount);
        context.setUnitPrice(unitPriceOverride != null ? unitPriceOverride : script.getPrice());
        context.setMemberCouponId(memberCouponId);
        context.setRequestPoints(pointsUsed);

        Member member = memberMapper.selectOne(Wrappers.<Member>lambdaQuery()
                .eq(Member::getUserId, userId).last("limit 1"));
        if (member != null) {
            context.setMember(member);
            context.setMemberId(member.getId());
            MemberLevel level = memberLevelMapper.selectById(member.getLevelId());
            context.setLevel(level);
        }

        if (memberCouponId != null) {
            MemberCoupon memberCoupon = memberCouponMapper.selectById(memberCouponId);
            if (memberCoupon != null) {
                context.setMemberCoupon(memberCoupon);
                context.setCoupon(couponMapper.selectById(memberCoupon.getCouponId()));
            }
        }

        if (withCandidates && member != null) {
            List<MemberCoupon> candidates = memberCouponMapper.selectList(Wrappers.<MemberCoupon>lambdaQuery()
                    .eq(MemberCoupon::getUserId, userId)
                    .eq(MemberCoupon::getStatus, com.jubensha.store.marketing.enums.MemberCouponStatus.UNUSED)
                    .orderByDesc(MemberCoupon::getId));
            context.setCandidateCoupons(candidates);
            List<Coupon> templates = candidates.isEmpty() ? Collections.emptyList()
                    : couponMapper.selectBatchIds(candidates.stream().map(MemberCoupon::getCouponId).toList());
            context.setCandidateCouponTemplates(templates);
        }
        return context;
    }
}
