package com.jubensha.store.member;

import com.jubensha.store.member.entity.Member;
import com.jubensha.store.member.enums.BalanceFlowType;
import com.jubensha.store.member.mapper.BalanceFlowMapper;
import com.jubensha.store.member.mapper.MemberLevelMapper;
import com.jubensha.store.member.mapper.MemberMapper;
import com.jubensha.store.member.mapper.PointsFlowMapper;
import com.jubensha.store.member.mapper.RechargeRuleMapper;
import com.jubensha.store.member.service.MemberService;
import com.jubensha.store.member.service.impl.MemberServiceImpl;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.system.service.SystemConfigService;
import com.jubensha.store.user.mapper.SysUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 会员余额/积分变更单测（Mockito）。
 *
 * <p>重点验证：余额变更必须写流水、赠送金优先扣减、余额不足直接失败。</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("会员余额与积分")
class MemberServiceTest {

    @Mock
    private MemberMapper memberMapper;
    @Mock
    private MemberLevelMapper memberLevelMapper;
    @Mock
    private BalanceFlowMapper balanceFlowMapper;
    @Mock
    private PointsFlowMapper pointsFlowMapper;
    @Mock
    private RechargeRuleMapper rechargeRuleMapper;
    @Mock
    private SysUserMapper sysUserMapper;
    @Mock
    private SystemConfigService systemConfigService;

    @InjectMocks
    private MemberServiceImpl memberService;

    private Member member;

    @BeforeEach
    void setUp() {
        member = new Member();
        member.setId(1L);
        member.setUserId(100L);
        member.setBalance(new BigDecimal("100.00"));
        member.setGiftBalance(new BigDecimal("50.00"));
        member.setPoints(500);
        member.setTotalConsume(new BigDecimal("200.00"));
        member.setLevelId(1L);
    }

    @Test
    @DisplayName("扣款优先使用赠送金，并记录变更前后快照")
    void decreaseUsesGiftFirst() {
        when(memberMapper.selectById(1L)).thenReturn(member);

        memberService.decrease(1L, new BigDecimal("30.00"), BalanceFlowType.CONSUME, "ORDER", 1L, "消费扣款", 1L);

        assertThat(member.getGiftBalance()).isEqualByComparingTo("20.00");
        assertThat(member.getBalance()).isEqualByComparingTo("100.00");

        ArgumentCaptor<com.jubensha.store.member.entity.BalanceFlow> captor =
                ArgumentCaptor.forClass(com.jubensha.store.member.entity.BalanceFlow.class);
        verify(balanceFlowMapper, times(1)).insert(captor.capture());
        assertThat(captor.getValue().getAmount()).isEqualByComparingTo("0.00");
        assertThat(captor.getValue().getGiftAmount()).isEqualByComparingTo("-30.00");
        assertThat(captor.getValue().getBeforeBalance()).isEqualByComparingTo("100.00");
        assertThat(captor.getValue().getAfterBalance()).isEqualByComparingTo("100.00");
    }

    @Test
    @DisplayName("赠送金不足时，差额从本金扣除")
    void decreaseUsesPrincipalWhenGiftInsufficient() {
        when(memberMapper.selectById(1L)).thenReturn(member);

        memberService.decrease(1L, new BigDecimal("120.00"), BalanceFlowType.CONSUME, "ORDER", 1L, null, 1L);

        assertThat(member.getGiftBalance()).isEqualByComparingTo("0.00");
        assertThat(member.getBalance()).isEqualByComparingTo("30.00");
    }

    @Test
    @DisplayName("余额不足时抛出 60002 且不写流水")
    void decreaseInsufficientBalance() {
        when(memberMapper.selectById(1L)).thenReturn(member);

        assertThatThrownBy(() -> memberService.decrease(1L, new BigDecimal("999.00"),
                BalanceFlowType.CONSUME, "ORDER", 1L, null, 1L))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).getCode())
                .isEqualTo(60002);
        verify(balanceFlowMapper, never()).insert(any(com.jubensha.store.member.entity.BalanceFlow.class));
        verify(memberMapper, never()).updateById(any(Member.class));
    }

    @Test
    @DisplayName("充值增加本金与赠送金并写流水")
    void increaseWritesFlow() {
        when(memberMapper.selectById(1L)).thenReturn(member);

        memberService.increase(1L, new BigDecimal("500.00"), new BigDecimal("80.00"),
                BalanceFlowType.RECHARGE, "RECHARGE", null, "充500送80", 1L);

        assertThat(member.getBalance()).isEqualByComparingTo("600.00");
        assertThat(member.getGiftBalance()).isEqualByComparingTo("130.00");
        verify(balanceFlowMapper, times(1)).insert(any(com.jubensha.store.member.entity.BalanceFlow.class));
    }

    @Test
    @DisplayName("积分变更写流水并保留前后值")
    void changePointsWritesFlow() {
        when(memberMapper.selectById(1L)).thenReturn(member);

        memberService.changePoints(1L, com.jubensha.store.member.enums.PointsFlowType.EARN, 120,
                "ORDER", 1L, "消费赠送", 1L);

        assertThat(member.getPoints()).isEqualTo(620);
        ArgumentCaptor<com.jubensha.store.member.entity.PointsFlow> captor =
                ArgumentCaptor.forClass(com.jubensha.store.member.entity.PointsFlow.class);
        verify(pointsFlowMapper).insert(captor.capture());
        assertThat(captor.getValue().getBeforePoints()).isEqualTo(500);
        assertThat(captor.getValue().getAfterPoints()).isEqualTo(620);
        assertThat(captor.getValue().getPoints()).isEqualTo(120);
    }

    @Test
    @DisplayName("积分不足时抛出 60003")
    void changePointsInsufficient() {
        when(memberMapper.selectById(1L)).thenReturn(member);

        assertThatThrownBy(() -> memberService.changePoints(1L,
                com.jubensha.store.member.enums.PointsFlowType.USE, -1000, "ORDER", 1L, null, 1L))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).getCode())
                .isEqualTo(60003);
        verify(pointsFlowMapper, never()).insert(any(com.jubensha.store.member.entity.PointsFlow.class));
    }
}
