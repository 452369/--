package com.jubensha.store.common.exception;

import com.jubensha.store.common.enums.ErrorCode;
import lombok.Getter;

import java.io.Serial;
import java.util.Arrays;
import java.util.Objects;

/**
 * 业务异常。所有可预期的业务失败都应抛出该异常，由 GlobalExceptionHandler 统一转换为 Result。
 */
@Getter
public class BizException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final int code;

    /** 附加数据，例如冲突的排班详情，前端可据此做高亮展示 */
    private final transient Object payload;

    public BizException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
        this.payload = null;
    }

    public BizException(ErrorCode errorCode, String message) {
        super(message);
        this.code = errorCode.getCode();
        this.payload = null;
    }

    /** 使用 String.format 填充错误码模板，如 "开场前 %s 小时内不允许退出拼局"。 */
    public BizException(ErrorCode errorCode, Object... args) {
        super(args == null || args.length == 0 ? errorCode.getMessage()
                : String.format(errorCode.getMessage(), args));
        this.code = errorCode.getCode();
        this.payload = null;
    }

    public BizException(ErrorCode errorCode, Object payload, String message) {
        super(message);
        this.code = errorCode.getCode();
        this.payload = payload;
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
        this.payload = null;
    }

    public static BizException of(ErrorCode errorCode) {
        return new BizException(errorCode);
    }

    /** 条件成立时抛出异常，简化 Service 中的防御式代码。 */
    public static void throwIf(boolean condition, ErrorCode errorCode) {
        if (condition) {
            throw new BizException(errorCode);
        }
    }

    public static void throwIf(boolean condition, ErrorCode errorCode, Object... args) {
        if (condition) {
            throw new BizException(errorCode, args);
        }
    }

    public static <T> void throwIfNull(T target, ErrorCode errorCode) {
        if (Objects.isNull(target)) {
            throw new BizException(errorCode);
        }
    }

    @Override
    public String toString() {
        return "BizException{code=" + code + ", message=" + getMessage() + ", stack="
                + Arrays.toString(getStackTrace()) + "}";
    }
}
