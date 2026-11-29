package com.jubensha.store.session.statemachine;

import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.statemachine.StateMachine;
import com.jubensha.store.session.enums.SessionEvent;
import com.jubensha.store.session.enums.SessionStatus;
import org.springframework.stereotype.Component;

/**
 * 场次状态机。
 *
 * <pre>
 * CONFIRMED --START---> PLAYING --FINISH--> FINISHED
 * CONFIRMED --CANCEL--> CANCELLED
 * PLAYING   --CANCEL--> CANCELLED
 * </pre>
 */
@Component
public class SessionStateMachine {

    private static final StateMachine<SessionStatus> MACHINE = StateMachine.<SessionStatus>builder()
            .transition(SessionStatus.CONFIRMED, SessionEvent.START.getCode(), SessionStatus.PLAYING)
            .transition(SessionStatus.CONFIRMED, SessionEvent.FINISH.getCode(), SessionStatus.FINISHED)
            .transition(SessionStatus.CONFIRMED, SessionEvent.CANCEL.getCode(), SessionStatus.CANCELLED)
            .transition(SessionStatus.PLAYING, SessionEvent.FINISH.getCode(), SessionStatus.FINISHED)
            .transition(SessionStatus.PLAYING, SessionEvent.CANCEL.getCode(), SessionStatus.CANCELLED)
            .illegalErrorCode(ErrorCode.GROUP_STATUS_ILLEGAL)
            .terminal(SessionStatus.FINISHED, SessionStatus.CANCELLED)
            .build();

    public SessionStatus fire(SessionStatus current, SessionEvent event) {
        return MACHINE.fire(current, event.getCode());
    }
}
