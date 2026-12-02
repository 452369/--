package com.jubensha.store.statistics;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.jubensha.store.dm.service.DmScheduleService;
import com.jubensha.store.order.entity.Order;
import com.jubensha.store.order.enums.OrderStatus;
import com.jubensha.store.order.mapper.OrderMapper;
import com.jubensha.store.script.mapper.ScriptMapper;
import com.jubensha.store.session.mapper.PlaySessionMapper;
import com.jubensha.store.statistics.entity.DailyStat;
import com.jubensha.store.statistics.mapper.DailyStatMapper;
import com.jubensha.store.statistics.service.impl.StatisticsServiceImpl;
import com.jubensha.store.statistics.vo.RepeatVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 复购率口径测试：按统计周期内订单次数计算，而不是会员全生命周期累计场次。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("复购率口径")
class StatisticsRepeatTest {

    @Mock private DailyStatMapper dailyStatMapper;
    @Mock private OrderMapper orderMapper;
    @Mock private PlaySessionMapper playSessionMapper;
    @Mock private com.jubensha.store.member.mapper.MemberMapper memberMapper;
    @Mock private ScriptMapper scriptMapper;
    @Mock private DmScheduleService dmScheduleService;

    @InjectMocks
    private StatisticsServiceImpl statisticsService;

    private Order paidOrder(Long userId, int day) {
        Order order = new Order();
        order.setUserId(userId);
        order.setStatus(OrderStatus.PAID);
        order.setPaidAmount(new BigDecimal("100.00"));
        order.setPayTime(LocalDateTime.of(2026, 11, day, 12, 0));
        return order;
    }

    @Test
    @DisplayName("周期内消费 2 次的会员才计入复购")
    void repeatUsesOrdersWithinPeriod() {
        when(orderMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                paidOrder(1L, 3),
                paidOrder(1L, 12),
                paidOrder(2L, 5),
                paidOrder(3L, 20)));
        when(memberMapper.selectCount(any(Wrapper.class))).thenReturn(0L);

        RepeatVO vo = statisticsService.repeat(
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));

        assertThat(vo.getConsumeMembers()).isEqualTo(3);
        assertThat(vo.getRepeatMembers()).isEqualTo(1);
        assertThat(vo.getRepeatRate()).isEqualByComparingTo("33.33");
    }

    @Test
    @DisplayName("周期内没有订单时复购率为 0")
    void repeatWithoutOrders() {
        when(orderMapper.selectList(any(Wrapper.class))).thenReturn(List.of());

        RepeatVO vo = statisticsService.repeat(
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));

        assertThat(vo.getRepeatMembers()).isZero();
        assertThat(vo.getRepeatRate()).isEqualByComparingTo("0.00");
    }
}
