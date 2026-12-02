package com.jubensha.store.group.statemachine;

import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.common.statemachine.StateMachine;
import com.jubensha.store.group.enums.GroupEvent;
import com.jubensha.store.group.enums.GroupStatus;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * 拼局状态机。
 *
 * <p>迁移表（唯一的流转真相来源，业务代码不得自行判断状态跳转）：</p>
 * <pre>
 * WAITING_FORMING --FORM_FULL----------> FORMED
 * WAITING_FORMING --LOCK_MANUAL--------> PENDING_PAY
 * WAITING_FORMING --CONVERT_FULL_CAR---> PENDING_PAY
 * WAITING_FORMING --CANCEL-------------> CANCELLED
 * WAITING_FORMING --DISSOLVE-----------> DISSOLVED
 * FORMED          --PAY_SUCCESS--------> LOCKED          （满员且全员已付）
 * FORMED          --MEMBER_DROP--------> WAITING_FORMING （满员后有人支付超时/退出）
 * FORMED          --CREATE_ORDER-------> PENDING_PAY
 * FORMED          --CANCEL-------------> CANCELLED
 * FORMED          --DISSOLVE-----------> DISSOLVED
 * PENDING_PAY     --PAY_SUCCESS--------> LOCKED
 * PENDING_PAY     --DISSOLVE-----------> DISSOLVED
 * PENDING_PAY     --CANCEL-------------> CANCELLED
 * LOCKED          --FINISH-------------> COMPLETED
 * LOCKED          --CANCEL-------------> CANCELLED
 * </pre>
 */
@Component
public class GroupStateMachine {

    private static final StateMachine<GroupStatus> MACHINE = StateMachine.<GroupStatus>builder()
            .transition(GroupStatus.WAITING_FORMING, GroupEvent.FORM_FULL.getCode(), GroupStatus.FORMED)
            .transition(GroupStatus.WAITING_FORMING, GroupEvent.LOCK_MANUAL.getCode(), GroupStatus.PENDING_PAY)
            .transition(GroupStatus.WAITING_FORMING, GroupEvent.CONVERT_FULL_CAR.getCode(), GroupStatus.PENDING_PAY)
            .transition(GroupStatus.WAITING_FORMING, GroupEvent.CANCEL.getCode(), GroupStatus.CANCELLED)
            .transition(GroupStatus.WAITING_FORMING, GroupEvent.DISSOLVE.getCode(), GroupStatus.DISSOLVED)
            .transition(GroupStatus.FORMED, GroupEvent.CREATE_ORDER.getCode(), GroupStatus.PENDING_PAY)
            .transition(GroupStatus.FORMED, GroupEvent.PAY_SUCCESS.getCode(), GroupStatus.LOCKED)
            .transition(GroupStatus.FORMED, GroupEvent.MEMBER_DROP.getCode(), GroupStatus.WAITING_FORMING)
            .transition(GroupStatus.FORMED, GroupEvent.CANCEL.getCode(), GroupStatus.CANCELLED)
            .transition(GroupStatus.FORMED, GroupEvent.DISSOLVE.getCode(), GroupStatus.DISSOLVED)
            .transition(GroupStatus.PENDING_PAY, GroupEvent.PAY_SUCCESS.getCode(), GroupStatus.LOCKED)
            .transition(GroupStatus.PENDING_PAY, GroupEvent.CANCEL.getCode(), GroupStatus.CANCELLED)
            .transition(GroupStatus.PENDING_PAY, GroupEvent.DISSOLVE.getCode(), GroupStatus.DISSOLVED)
            .transition(GroupStatus.LOCKED, GroupEvent.FINISH.getCode(), GroupStatus.COMPLETED)
            .transition(GroupStatus.LOCKED, GroupEvent.CANCEL.getCode(), GroupStatus.CANCELLED)
            .illegalErrorCode(ErrorCode.GROUP_STATUS_ILLEGAL)
            .terminal(GroupStatus.COMPLETED, GroupStatus.CANCELLED, GroupStatus.DISSOLVED)
            .build();

    /**
     * 执行状态迁移。
     *
     * @throws BizException 非法流转（错误码 30002），message 中带上允许的操作
     */
    public GroupStatus fire(GroupStatus current, GroupEvent event) {
        if (!MACHINE.canFire(current, event.getCode())) {
            throw new BizException(ErrorCode.GROUP_STATUS_ILLEGAL,
                    "拼局当前状态为「" + current.getLabel() + "」，不允许执行「" + event.getLabel()
                            + "」操作，当前可选操作：" + allowedActions(current));
        }
        return MACHINE.fire(current, event.getCode());
    }

    public boolean canFire(GroupStatus current, GroupEvent event) {
        return MACHINE.canFire(current, event.getCode());
    }

    public Set<GroupStatus> allowedTargets(GroupStatus current) {
        return MACHINE.allowedTargets(current);
    }

    /** 当前状态允许的后续操作（返回事件的中文说明，用于前端提示与错误消息） */
    public Set<String> allowedActions(GroupStatus current) {
        return MACHINE.allowedEvents(current).stream()
                .map(code -> {
                    for (GroupEvent event : GroupEvent.values()) {
                        if (event.getCode().equals(code)) {
                            return event.getLabel();
                        }
                    }
                    return code;
                })
                .collect(Collectors.toCollection(java.util.LinkedHashSet::new));
    }

    public boolean isTerminal(GroupStatus status) {
        return MACHINE.isTerminal(status);
    }

    /** 是否处于可报名状态 */
    public void assertRecruiting(GroupStatus current) {
        if (!current.recruiting()) {
            throw new BizException(ErrorCode.GROUP_STATUS_ILLEGAL,
                    "拼局当前状态为「" + current.getLabel() + "」，无法继续报名");
        }
    }
}
