package com.jubensha.store.member.service;

import com.jubensha.store.common.result.PageQuery;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.member.dto.MemberQueryDTO;
import com.jubensha.store.member.dto.PointsAdjustDTO;
import com.jubensha.store.member.dto.RechargeDTO;
import com.jubensha.store.member.entity.BalanceFlow;
import com.jubensha.store.member.entity.Member;
import com.jubensha.store.member.entity.PointsFlow;
import com.jubensha.store.member.enums.BalanceFlowType;
import com.jubensha.store.member.enums.PointsFlowType;
import com.jubensha.store.member.vo.BalanceFlowVO;
import com.jubensha.store.member.vo.MemberDetailVO;
import com.jubensha.store.member.vo.MemberVO;
import com.jubensha.store.member.vo.PointsFlowVO;
import java.math.BigDecimal;

/**
 * MemberService 服务接口。
 */
public interface MemberService {

    PageResult<MemberVO> page(MemberQueryDTO query);

    MemberDetailVO get(Long memberId);

    MemberVO me(Long userId);

    void assertReadable(Long memberId);

    PageResult<BalanceFlowVO> balanceFlows(Long memberId, PageQuery query);

    PageResult<PointsFlowVO> pointsFlows(Long memberId, PageQuery query);

    Member createForUser(Long userId, String nickname);

    BalanceFlowVO rechargeByUser(Long userId, RechargeDTO dto);

    BalanceFlowVO recharge(Long memberId, RechargeDTO dto, Long operatorId);

    void adjustPoints(Long memberId, PointsAdjustDTO dto, Long operatorId);

    BalanceFlow increase(Long memberId, BigDecimal principal, BigDecimal gift, BalanceFlowType type, String bizType, Long bizId, String remark, Long operatorId);

    BalanceFlow decrease(Long memberId, BigDecimal amount, BalanceFlowType type, String bizType, Long bizId, String remark, Long operatorId);

    PointsFlow changePoints(Long memberId, PointsFlowType type, int points, String bizType, Long bizId, String remark, Long operatorId);

    void accumulateConsume(Long memberId, BigDecimal amount);

    /**
     * 整单退款时回退累计消费与到店场次（totalConsume - amount、totalSessions - 1），
     * 回退后重新尝试升降级。仅用于整单退款，部分退款不回退。
     */
    void deductConsume(Long memberId, BigDecimal amount);

    void upgradeIfNeeded(Long memberId);

    Member findByUserId(Long userId);

    Member requireMember(Long memberId);
}
