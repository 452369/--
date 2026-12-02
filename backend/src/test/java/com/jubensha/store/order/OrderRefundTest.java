package com.jubensha.store.order;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.jubensha.store.common.lock.DistributedLock;
import com.jubensha.store.group.mapper.GroupMemberMapper;
import com.jubensha.store.group.mapper.ScriptGroupMapper;
import com.jubensha.store.marketing.service.CouponService;
import com.jubensha.store.member.mapper.MemberLevelMapper;
import com.jubensha.store.member.service.MemberService;
import com.jubensha.store.order.dto.RefundDTO;
import com.jubensha.store.order.entity.Order;
import com.jubensha.store.order.entity.PaymentRecord;
import com.jubensha.store.order.entity.RefundRecord;
import com.jubensha.store.order.enums.OrderStatus;
import com.jubensha.store.order.enums.PayChannel;
import com.jubensha.store.order.enums.PaymentStatus;
import com.jubensha.store.order.mapper.OrderMapper;
import com.jubensha.store.order.mapper.OrderPlayerMapper;
import com.jubensha.store.order.mapper.PaymentRecordMapper;
import com.jubensha.store.order.mapper.RefundRecordMapper;
import com.jubensha.store.order.service.impl.OrderServiceImpl;
import com.jubensha.store.order.service.payment.PaymentGatewayFactory;
import com.jubensha.store.order.service.settlement.SettlementContextBuilder;
import com.jubensha.store.order.service.settlement.SettlementEngine;
import com.jubensha.store.order.statemachine.OrderStateMachine;
import com.jubensha.store.order.vo.RefundVO;
import com.jubensha.store.community.mapper.ReviewMapper;
import com.jubensha.store.script.mapper.ScriptMapper;
import com.jubensha.store.session.mapper.PlaySessionMapper;
import com.jubensha.store.system.enums.MessageType;
import com.jubensha.store.system.service.MessageService;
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
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 退款违约金测试：实际退回金额必须扣除违约金，不能全额退还。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("订单退款违约金")
class OrderRefundTest {

    @Mock private OrderMapper orderMapper;
    @Mock private OrderPlayerMapper orderPlayerMapper;
    @Mock private PaymentRecordMapper paymentRecordMapper;
    @Mock private RefundRecordMapper refundRecordMapper;
    @Mock private ScriptGroupMapper scriptGroupMapper;
    @Mock private GroupMemberMapper groupMemberMapper;
    @Mock private ScriptMapper scriptMapper;
    @Mock private PlaySessionMapper playSessionMapper;
    @Mock private ReviewMapper reviewMapper;
    @Mock private SysUserMapper sysUserMapper;
    @Mock private MemberLevelMapper memberLevelMapper;
    @Mock private SettlementEngine settlementEngine;
    @Mock private SettlementContextBuilder contextBuilder;
    @Mock private MemberService memberService;
    @Mock private CouponService couponService;
    @Mock private MessageService messageService;
    @Mock private SystemConfigService configService;
    @Mock private OrderStateMachine orderStateMachine;
    @Mock private PaymentGatewayFactory paymentGatewayFactory;
    @Mock private DistributedLock distributedLock;
    @Mock private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private OrderServiceImpl orderService;

    private Order order;

    @BeforeEach
    void setUp() {
        order = new Order();
        order.setId(1L);
        order.setOrderNo("ORDER202611300001");
        order.setUserId(100L);
        order.setMemberId(5L);
        order.setScriptId(10L);
        order.setStatus(OrderStatus.PAID);
        order.setPaidAmount(new BigDecimal("100.00"));
        order.setRefundAmount(BigDecimal.ZERO);
    }

    private void stubCommon(PaymentRecord payment) {
        when(orderMapper.selectById(1L)).thenReturn(order);
        when(paymentRecordMapper.selectOne(any(Wrapper.class))).thenReturn(payment);
        when(configService.getInt("order.cancel.free.hours", 24)).thenReturn(24);
        when(configService.getDecimal(eq("order.cancel.fee.rate"), any(BigDecimal.class)))
                .thenReturn(new BigDecimal("0.30"));
    }

    @Test
    @DisplayName("开场前 24 小时内退款扣除 30% 违约金")
    void refundDeductsFee() {
        order.setSessionStartTime(LocalDateTime.now().plusHours(2));
        PaymentRecord payment = new PaymentRecord();
        payment.setId(9L);
        payment.setChannel(PayChannel.BALANCE);
        payment.setStatus(PaymentStatus.SUCCESS);
        stubCommon(payment);

        RefundDTO dto = new RefundDTO();
        dto.setReason("临时有事");
        RefundVO vo = orderService.refund(1L, dto, 1L, true);

        assertThat(vo.getAmount()).isEqualByComparingTo("70.00");
        assertThat(vo.getFee()).isEqualByComparingTo("30.00");

        ArgumentCaptor<RefundRecord> recordCaptor = ArgumentCaptor.forClass(RefundRecord.class);
        verify(refundRecordMapper).insert(recordCaptor.capture());
        assertThat(recordCaptor.getValue().getAmount()).isEqualByComparingTo("70.00");
        assertThat(recordCaptor.getValue().getFee()).isEqualByComparingTo("30.00");

        verify(memberService).increase(eq(5L), eq(new BigDecimal("70.00")), any(BigDecimal.class),
                any(), anyString(), eq(1L), anyString(), eq(1L));
        assertThat(order.getRefundAmount()).isEqualByComparingTo("70.00");
        verify(messageService).send(eq(100L), eq(MessageType.ORDER_REFUNDED), anyString(),
                org.mockito.ArgumentMatchers.contains("70.00"), eq(1L));
    }

    @Test
    @DisplayName("免费取消窗口外退款不收违约金")
    void refundOutsideFeeWindowKeepsFullAmount() {
        order.setSessionStartTime(LocalDateTime.now().plusHours(48));
        PaymentRecord payment = new PaymentRecord();
        payment.setId(10L);
        payment.setChannel(PayChannel.BALANCE);
        payment.setStatus(PaymentStatus.SUCCESS);
        stubCommon(payment);

        RefundDTO dto = new RefundDTO();
        dto.setReason("提前取消");
        RefundVO vo = orderService.refund(1L, dto, 1L, true);

        assertThat(vo.getAmount()).isEqualByComparingTo("100.00");
        assertThat(vo.getFee()).isEqualByComparingTo("0.00");
        verify(memberService).increase(eq(5L), eq(new BigDecimal("100.00")), any(BigDecimal.class),
                any(), anyString(), eq(1L), anyString(), eq(1L));
    }
}
