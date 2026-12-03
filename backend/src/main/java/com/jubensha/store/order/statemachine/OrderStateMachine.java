package com.jubensha.store.order.statemachine;

import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.statemachine.StateMachine;
import com.jubensha.store.order.enums.OrderEvent;
import com.jubensha.store.order.enums.OrderStatus;
import org.springframework.stereotype.Component;

/**
 * 订单状态机。
 *
 * <pre>
 * PENDING_PAY --PAY------> PAID
 * PENDING_PAY --CANCEL---> CANCELLED
 * PENDING_PAY --TIMEOUT--> CANCELLED
 * PAID        --REFUND---> REFUNDED  (门店直接退款)
 * PAID        --REFUND_APPLY--> REFUNDING
 * REFUNDING   --REFUND-----> REFUNDED (审核同意)
 * REFUNDING   --REFUND_REJECT--> PAID (审核拒绝/用户撤回)
 * PAID        --CANCEL---> CANCELLED
 * PAID        --FINISH---> COMPLETED
 * </pre>
 */
@Component
public class OrderStateMachine {

    private static final StateMachine<OrderStatus> MACHINE = StateMachine.<OrderStatus>builder()
            .transition(OrderStatus.PENDING_PAY, OrderEvent.PAY.getCode(), OrderStatus.PAID)
            .transition(OrderStatus.PENDING_PAY, OrderEvent.CANCEL.getCode(), OrderStatus.CANCELLED)
            .transition(OrderStatus.PENDING_PAY, OrderEvent.TIMEOUT.getCode(), OrderStatus.CANCELLED)
            .transition(OrderStatus.PAID, OrderEvent.CANCEL.getCode(), OrderStatus.CANCELLED)
            .transition(OrderStatus.PAID, OrderEvent.REFUND.getCode(), OrderStatus.REFUNDED)
            .transition(OrderStatus.PAID, OrderEvent.REFUND_APPLY.getCode(), OrderStatus.REFUNDING)
            .transition(OrderStatus.REFUNDING, OrderEvent.REFUND.getCode(), OrderStatus.REFUNDED)
            .transition(OrderStatus.REFUNDING, OrderEvent.REFUND_REJECT.getCode(), OrderStatus.PAID)
            .transition(OrderStatus.PAID, OrderEvent.FINISH.getCode(), OrderStatus.COMPLETED)
            .illegalErrorCode(ErrorCode.ORDER_STATUS_ILLEGAL)
            .terminal(OrderStatus.COMPLETED, OrderStatus.CANCELLED, OrderStatus.REFUNDED)
            .build();

    public OrderStatus fire(OrderStatus current, OrderEvent event) {
        return MACHINE.fire(current, event.getCode());
    }

    public boolean canFire(OrderStatus current, OrderEvent event) {
        return MACHINE.canFire(current, event.getCode());
    }

    public boolean isTerminal(OrderStatus status) {
        return MACHINE.isTerminal(status);
    }
}
