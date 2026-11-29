package com.jubensha.store.common.log;

/**
 * 操作日志记录器契约（由 system 模块实现）。
 */
public interface OperLogRecorder {

    /**
     * 异步记录一次操作日志，实现方不得向调用方抛出异常。
     */
    void record(OperLogPayload payload);
}
