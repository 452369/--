package com.jubensha.store.group;

import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.group.enums.GroupEvent;
import com.jubensha.store.group.enums.GroupStatus;
import com.jubensha.store.group.statemachine.GroupStateMachine;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 拼局状态机单测：覆盖主流程、异常流转与终态判定。
 */
@DisplayName("拼局状态机")
class GroupStateMachineTest {

    private final GroupStateMachine machine = new GroupStateMachine();

    @Test
    @DisplayName("主流程：待成团 -> 已成团 -> 待支付 -> 已锁定 -> 已完成")
    void mainFlow() {
        GroupStatus status = GroupStatus.WAITING_FORMING;
        status = machine.fire(status, GroupEvent.FORM_FULL);
        assertThat(status).isEqualTo(GroupStatus.FORMED);

        status = machine.fire(status, GroupEvent.CREATE_ORDER);
        assertThat(status).isEqualTo(GroupStatus.PENDING_PAY);

        status = machine.fire(status, GroupEvent.PAY_SUCCESS);
        assertThat(status).isEqualTo(GroupStatus.LOCKED);

        status = machine.fire(status, GroupEvent.FINISH);
        assertThat(status).isEqualTo(GroupStatus.COMPLETED);
        assertThat(machine.isTerminal(status)).isTrue();
    }

    @Test
    @DisplayName("未满员到截止时间：待成团 -> 已解散")
    void dissolveWhenTimeout() {
        assertThat(machine.fire(GroupStatus.WAITING_FORMING, GroupEvent.DISSOLVE))
                .isEqualTo(GroupStatus.DISSOLVED);
    }

    @Test
    @DisplayName("店长手动锁局：待成团 -> 待支付")
    void manualLock() {
        assertThat(machine.fire(GroupStatus.WAITING_FORMING, GroupEvent.LOCK_MANUAL))
                .isEqualTo(GroupStatus.PENDING_PAY);
    }

    @Test
    @DisplayName("非法流转应抛出 30002，并提示当前状态允许的操作")
    void illegalTransition() {
        assertThatThrownBy(() -> machine.fire(GroupStatus.WAITING_FORMING, GroupEvent.PAY_SUCCESS))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("待成团")
                .extracting(e -> ((BizException) e).getCode())
                .isEqualTo(30002);
    }

    @Test
    @DisplayName("终态不可再流转")
    void terminalCannotTransfer() {
        assertThatThrownBy(() -> machine.fire(GroupStatus.DISSOLVED, GroupEvent.FORM_FULL))
                .isInstanceOf(BizException.class);
        assertThat(machine.canFire(GroupStatus.COMPLETED, GroupEvent.FINISH)).isFalse();
    }

    @Test
    @DisplayName("可报名状态判定")
    void recruitingRule() {
        assertThat(GroupStatus.WAITING_FORMING.recruiting()).isTrue();
        assertThat(GroupStatus.FORMED.recruiting()).isTrue();
        assertThat(GroupStatus.PENDING_PAY.recruiting()).isFalse();
        assertThat(GroupStatus.LOCKED.recruiting()).isFalse();
    }

    @Test
    @DisplayName("已锁定状态允许的后续操作仅为完成或取消")
    void allowedActions() {
        assertThat(machine.allowedActions(GroupStatus.LOCKED))
                .containsExactlyInAnyOrder("场次完成", "取消");
    }
}
