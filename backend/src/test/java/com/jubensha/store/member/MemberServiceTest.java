package com.jubensha.store.member;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.member.dto.RechargeDTO;
import com.jubensha.store.member.entity.BalanceFlow;
import com.jubensha.store.member.entity.Member;
import com.jubensha.store.member.entity.PointsFlow;
import com.jubensha.store.member.entity.RechargeRule;
import com.jubensha.store.member.enums.BalanceFlowType;
import com.jubensha.store.member.enums.PointsFlowType;
import com.jubensha.store.member.mapper.BalanceFlowMapper;
import com.jubensha.store.member.mapper.MemberLevelMapper;
import com.jubensha.store.member.mapper.MemberMapper;
import com.jubensha.store.member.mapper.PointsFlowMapper;
import com.jubensha.store.member.mapper.RechargeRuleMapper;
import com.jubensha.store.member.service.MemberService;
import com.jubensha.store.member.service.impl.MemberServiceImpl;
import com.jubensha.store.system.service.SystemConfigService;
import com.jubensha.store.user.mapper.SysUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 会员余额/积分变更单测（Mockito）。
 *
 * <p>余额与积分已改为数据库条件原子更新，因此 Mock 需模拟
 * 「UPDATE 成功 -> 再次查询得到更新后的实体」，并断言条件更新 SQL 与流水快照。</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("会员余额与积分（原子更新）")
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

    private Member snapshot;

    @BeforeEach
    void setUp() {
        snapshot = new Member();
        snapshot.setId(1L);
        snapshot.setUserId(100L);
        snapshot.setBalance(new BigDecimal("100.00"));
        snapshot.setGiftBalance(new BigDecimal("50.00"));
        snapshot.setPoints(500);
        snapshot.setTotalConsume(new BigDecimal("200.00"));
        snapshot.setLevelId(1L);
    }

    private Member updated(String balance, String giftBalance, Integer points) {
        Member member = new Member();
        member.setId(1L);
        member.setUserId(100L);
        member.setBalance(new BigDecimal(balance));
        member.setGiftBalance(new BigDecimal(giftBalance));
        member.setPoints(points);
        member.setLevelId(1L);
        return member;
    }

    @SuppressWarnings("unchecked")
    private ArgumentCaptor<Wrapper<Member>> updateWrapperCaptor() {
        return ArgumentCaptor.forClass(Wrapper.class);
    }

    private void stubAtomicUpdate(int affectedRows) {
        when(memberMapper.update(isNull(), ArgumentMatchers.<Wrapper<Member>>any())).thenReturn(affectedRows);
    }

    @Test
    @DisplayName("扣款优先使用赠送金，条件更新成功且流水记录前后快照")
    void decreaseUsesGiftFirst() {
        when(memberMapper.selectById(1L)).thenReturn(snapshot, updated("100.00", "20.00", 500));
        stubAtomicUpdate(1);

        memberService.decrease(1L, new BigDecimal("30.00"), BalanceFlowType.CONSUME, "ORDER", 1L, "消费扣款", 1L);

        ArgumentCaptor<BalanceFlow> flowCaptor = ArgumentCaptor.forClass(BalanceFlow.class);
        verify(balanceFlowMapper).insert(flowCaptor.capture());
        assertThat(flowCaptor.getValue().getAmount()).isEqualByComparingTo("0.00");
        assertThat(flowCaptor.getValue().getGiftAmount()).isEqualByComparingTo("-30.00");
        assertThat(flowCaptor.getValue().getBeforeBalance()).isEqualByComparingTo("100.00");
        assertThat(flowCaptor.getValue().getAfterBalance()).isEqualByComparingTo("100.00");

        ArgumentCaptor<Wrapper<Member>> wrapperCaptor = updateWrapperCaptor();
        verify(memberMapper).update(isNull(), wrapperCaptor.capture());
        assertThat(wrapperCaptor.getValue().getSqlSet()).contains("gift_balance", "balance");
    }

    @Test
    @DisplayName("赠送金不足时差额从本金扣除")
    void decreaseUsesPrincipalWhenGiftInsufficient() {
        when(memberMapper.selectById(1L)).thenReturn(snapshot, updated("30.00", "0.00", 500));
        stubAtomicUpdate(1);

        memberService.decrease(1L, new BigDecimal("120.00"), BalanceFlowType.CONSUME, "ORDER", 1L, null, 1L);

        ArgumentCaptor<BalanceFlow> flowCaptor = ArgumentCaptor.forClass(BalanceFlow.class);
        verify(balanceFlowMapper).insert(flowCaptor.capture());
        assertThat(flowCaptor.getValue().getAmount()).isEqualByComparingTo("-70.00");
        assertThat(flowCaptor.getValue().getGiftAmount()).isEqualByComparingTo("-50.00");
    }

    @Test
    @DisplayName("余额不足时不执行更新也不写流水")
    void decreaseInsufficientBalance() {
        when(memberMapper.selectById(1L)).thenReturn(snapshot);

        assertThatThrownBy(() -> memberService.decrease(1L, new BigDecimal("999.00"),
                BalanceFlowType.CONSUME, "ORDER", 1L, null, 1L))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).getCode())
                .isEqualTo(60002);
        verify(memberMapper, never()).update(isNull(), ArgumentMatchers.<Wrapper<Member>>any());
        verify(balanceFlowMapper, never()).insert(any(BalanceFlow.class));
    }

    @Test
    @DisplayName("条件更新影响 0 行时按余额不足处理，不写流水")
    void decreaseConcurrencyFailure() {
        when(memberMapper.selectById(1L)).thenReturn(snapshot);
        stubAtomicUpdate(0);

        assertThatThrownBy(() -> memberService.decrease(1L, new BigDecimal("30.00"),
                BalanceFlowType.CONSUME, "ORDER", 1L, null, 1L))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).getCode())
                .isEqualTo(60002);
        verify(balanceFlowMapper, never()).insert(any(BalanceFlow.class));
    }

    @Test
    @DisplayName("余额增加使用条件更新并写流水")
    void increaseWritesFlow() {
        when(memberMapper.selectById(1L)).thenReturn(snapshot, updated("600.00", "130.00", 500));
        stubAtomicUpdate(1);

        memberService.increase(1L, new BigDecimal("500.00"), new BigDecimal("80.00"),
                BalanceFlowType.RECHARGE, "RECHARGE", null, "充500送80", 1L);

        ArgumentCaptor<BalanceFlow> flowCaptor = ArgumentCaptor.forClass(BalanceFlow.class);
        verify(balanceFlowMapper).insert(flowCaptor.capture());
        assertThat(flowCaptor.getValue().getAmount()).isEqualByComparingTo("500.00");
        assertThat(flowCaptor.getValue().getGiftAmount()).isEqualByComparingTo("80.00");
        assertThat(flowCaptor.getValue().getBeforeBalance()).isEqualByComparingTo("100.00");
        assertThat(flowCaptor.getValue().getAfterBalance()).isEqualByComparingTo("600.00");

        ArgumentCaptor<Wrapper<Member>> wrapperCaptor = updateWrapperCaptor();
        verify(memberMapper).update(isNull(), wrapperCaptor.capture());
        assertThat(wrapperCaptor.getValue().getSqlSet()).contains("balance", "gift_balance");
    }

    @Test
    @DisplayName("余额增加条件更新失败时抛出会员不存在")
    void increaseUpdateFailure() {
        when(memberMapper.selectById(1L)).thenReturn(snapshot);
        stubAtomicUpdate(0);

        assertThatThrownBy(() -> memberService.increase(1L, BigDecimal.ONE, BigDecimal.ZERO,
                BalanceFlowType.RECHARGE, "RECHARGE", null, null, 1L))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).getCode())
                .isEqualTo(60001);
        verify(balanceFlowMapper, never()).insert(any(BalanceFlow.class));
    }

    @Test
    @DisplayName("积分变更使用条件更新并保留前后值")
    void changePointsWritesFlow() {
        when(memberMapper.selectById(1L)).thenReturn(snapshot, updated("100.00", "50.00", 620));
        stubAtomicUpdate(1);

        memberService.changePoints(1L, PointsFlowType.EARN, 120, "ORDER", 1L, "消费赠送", 1L);

        ArgumentCaptor<PointsFlow> flowCaptor = ArgumentCaptor.forClass(PointsFlow.class);
        verify(pointsFlowMapper).insert(flowCaptor.capture());
        assertThat(flowCaptor.getValue().getBeforePoints()).isEqualTo(500);
        assertThat(flowCaptor.getValue().getAfterPoints()).isEqualTo(620);
        assertThat(flowCaptor.getValue().getPoints()).isEqualTo(120);

        ArgumentCaptor<Wrapper<Member>> wrapperCaptor = updateWrapperCaptor();
        verify(memberMapper).update(isNull(), wrapperCaptor.capture());
        assertThat(wrapperCaptor.getValue().getSqlSet()).contains("points");
    }

    @Test
    @DisplayName("积分不足导致条件更新影响 0 行时抛出 60003")
    void changePointsInsufficient() {
        when(memberMapper.selectById(1L)).thenReturn(snapshot);
        stubAtomicUpdate(0);

        assertThatThrownBy(() -> memberService.changePoints(1L, PointsFlowType.USE, -1000,
                "ORDER", 1L, null, 1L))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).getCode())
                .isEqualTo(60003);
        verify(pointsFlowMapper, never()).insert(any(PointsFlow.class));
    }

    @Test
    @DisplayName("充值时累计充值额使用独立条件累加，不依赖旧实体版本号")
    void rechargeUpdatesTotalRechargeWithSeparateAtomicUpdate() {
        RechargeRule rule = new RechargeRule();
        rule.setId(1L);
        rule.setRechargeAmount(new BigDecimal("100.00"));
        rule.setGiftAmount(new BigDecimal("20.00"));
        rule.setStatus(1);
        rule.setName("充100送20");

        when(rechargeRuleMapper.selectById(1L)).thenReturn(rule);
        when(memberMapper.selectById(1L)).thenReturn(snapshot, snapshot,
                updated("200.00", "70.00", 500), updated("200.00", "70.00", 500));
        stubAtomicUpdate(1);
        when(systemConfigService.getString("member.level.upgrade.mode", "CONSUME")).thenReturn("CONSUME");
        when(memberLevelMapper.selectList(any())).thenReturn(List.of());

        RechargeDTO dto = new RechargeDTO();
        dto.setRuleId(1L);
        memberService.recharge(1L, dto, 1L);

        ArgumentCaptor<Wrapper<Member>> wrapperCaptor = updateWrapperCaptor();
        verify(memberMapper, times(2)).update(isNull(), wrapperCaptor.capture());
        assertThat(wrapperCaptor.getAllValues().get(1).getSqlSet()).contains("total_recharge");
    }
}
