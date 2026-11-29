package com.jubensha.store.order;

import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.order.enums.OrderEvent;
import com.jubensha.store.order.enums.OrderStatus;
import com.jubensha.store.order.statemachine.OrderStateMachine;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 订单状态机单测。
 */
@DisplayName("订单状态机")
class OrderStateMachineTest {

    private final OrderStateMachine machine = new OrderStateMachine();

    @Test
    @DisplayName("支付成功：待支付 -> 已支付")
    void pay() {
        assertThat(machine.fire(OrderStatus.PENDING_PAY, OrderEvent.PAY)).isEqualTo(OrderStatus.PAID);
    }

    @Test
    @DisplayName("已支付订单不可再次支付（幂等保护）")
    void cannotPayTwice() {
        assertThatThrownBy(() -> machine.fire(OrderStatus.PAID, OrderEvent.PAY))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).getCode())
                .isEqualTo(40002);
    }

    @Test
    @DisplayName("超时关闭：待支付 -> 已取消")
    void timeout() {
        assertThat(machine.fire(OrderStatus.PENDING_PAY, OrderEvent.TIMEOUT)).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    @DisplayName("退款：已支付 -> 已退款")
    void refund() {
        assertThat(machine.fire(OrderStatus.PAID, OrderEvent.REFUND)).isEqualTo(OrderStatus.REFUNDED);
    }

    @Test
    @DisplayName("场次结束：已支付 -> 已完成")
    void finish() {
        assertThat(machine.fire(OrderStatus.PAID, OrderEvent.FINISH)).isEqualTo(OrderStatus.COMPLETED);
        assertThat(OrderStatus.COMPLETED.paid()).isTrue();
    }
}
