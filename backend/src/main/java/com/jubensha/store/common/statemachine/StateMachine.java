package com.jubensha.store.common.statemachine;

import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 通用状态机。
 *
 * <p>设计目标：把"状态流转"从散落各处的 if-else 中收敛成一张声明式迁移表，
 * 新增状态只需改配置，不需要改动业务代码。</p>
 *
 * <p>用法：</p>
 * <pre>
 * StateMachine&lt;GroupStatus&gt; machine = StateMachine.&lt;GroupStatus&gt;builder()
 *     .from(WAITING_FORMING).to(FORMED).on("FORM_FULL")
 *     .terminal(CANCELLED)
 *     .build();
 * machine.fire(current, "FORM_FULL");
 * </pre>
 *
 * @param <S> 状态枚举
 */
public class StateMachine<S extends Enum<S>> {

    /** (源状态, 事件) -> 目标状态 */
    private final Map<StateEvent<S>, S> transitions;
    /** 源状态 -> 可达目标状态集合 */
    private final Map<S, Set<S>> reachable;
    /** 终态集合 */
    private final Set<S> terminalStates;
    private final ErrorCode illegalErrorCode;

    private StateMachine(Map<StateEvent<S>, S> transitions, Set<S> terminalStates, ErrorCode illegalErrorCode) {
        this.transitions = transitions;
        this.terminalStates = terminalStates;
        this.illegalErrorCode = illegalErrorCode;
        this.reachable = new LinkedHashMap<>();
        transitions.forEach((key, target) ->
                this.reachable.computeIfAbsent(key.from(), k -> new LinkedHashSet<>()).add(target));
    }

    public static <S extends Enum<S>> Builder<S> builder() {
        return new Builder<>();
    }

    /** 执行状态迁移，非法迁移抛出业务异常 */
    public S fire(S current, String event) {
        S target = transitions.get(new StateEvent<>(current, event));
        if (target == null) {
            throw new BizException(illegalErrorCode, describe(current, event));
        }
        return target;
    }

    public boolean canFire(S current, String event) {
        return transitions.containsKey(new StateEvent<>(current, event));
    }

    /** 当前状态下允许迁移到的状态集合 */
    public Set<S> allowedTargets(S current) {
        return Collections.unmodifiableSet(reachable.getOrDefault(current, Collections.emptySet()));
    }

    /** 当前状态下允许触发的事件集合 */
    public Set<String> allowedEvents(S current) {
        Set<String> events = new LinkedHashSet<>();
        transitions.forEach((key, value) -> {
            if (Objects.equals(key.from(), current)) {
                events.add(key.event());
            }
        });
        return Collections.unmodifiableSet(events);
    }

    public boolean isTerminal(S state) {
        return terminalStates.contains(state);
    }

    public boolean isReachable(S from, S to) {
        return allowedTargets(from).contains(to);
    }

    /**
     * 校验"当前状态必须属于给定集合"，用于前置业务校验（如"仅待支付状态可支付"）。
     */
    public void assertIn(S current, ErrorCode errorCode, S... allowed) {
        for (S item : allowed) {
            if (item == current) {
                return;
            }
        }
        throw new BizException(errorCode, "当前状态为 " + current + "，允许的状态为 " + List.of(allowed));
    }

    private String describe(S current, String event) {
        return String.format("状态 %s 不允许执行 %s 操作，可选操作: %s", current, event, allowedEvents(current));
    }

    private record StateEvent<S>(S from, String event) {
    }

    /** 状态机构造器 */
    public static class Builder<S extends Enum<S>> {

        private final Map<StateEvent<S>, S> transitions = new LinkedHashMap<>();
        private final Set<S> terminalStates = new LinkedHashSet<>();
        private ErrorCode illegalErrorCode = ErrorCode.PARAM_ERROR;

        /** 声明一条迁移：from --event--> to */
        public Builder<S> transition(S from, String event, S to) {
            transitions.put(new StateEvent<>(from, event), to);
            return this;
        }

        public Builder<S> terminal(S... states) {
            Collections.addAll(terminalStates, states);
            return this;
        }

        public Builder<S> illegalErrorCode(ErrorCode errorCode) {
            this.illegalErrorCode = errorCode;
            return this;
        }

        public StateMachine<S> build() {
            return new StateMachine<>(transitions, terminalStates, illegalErrorCode);
        }
    }
}
