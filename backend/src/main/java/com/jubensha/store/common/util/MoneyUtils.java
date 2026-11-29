package com.jubensha.store.common.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 金额计算工具。
 * <p>统一 2 位小数、四舍五入、null 安全，避免各处重复写 setScale。</p>
 */
public final class MoneyUtils {

    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    public static final int SCALE = 2;

    private MoneyUtils() {
    }

    public static BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public static BigDecimal scale(BigDecimal value) {
        return nullToZero(value).setScale(SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal add(BigDecimal... values) {
        BigDecimal result = BigDecimal.ZERO;
        for (BigDecimal v : values) {
            result = result.add(nullToZero(v));
        }
        return scale(result);
    }

    public static BigDecimal subtract(BigDecimal a, BigDecimal b) {
        return scale(nullToZero(a).subtract(nullToZero(b)));
    }

    public static BigDecimal multiply(BigDecimal a, BigDecimal b) {
        return scale(nullToZero(a).multiply(nullToZero(b)));
    }

    public static BigDecimal multiply(BigDecimal a, int times) {
        return scale(nullToZero(a).multiply(BigDecimal.valueOf(times)));
    }

    /** 结果不小于 0，用于优惠计算 */
    public static BigDecimal notNegative(BigDecimal value) {
        BigDecimal v = scale(value);
        return v.signum() < 0 ? ZERO : v;
    }

    /** a 与 b 取较小值 */
    public static BigDecimal min(BigDecimal a, BigDecimal b) {
        return nullToZero(a).compareTo(nullToZero(b)) <= 0 ? scale(a) : scale(b);
    }

    public static boolean gt(BigDecimal a, BigDecimal b) {
        return nullToZero(a).compareTo(nullToZero(b)) > 0;
    }

    public static boolean gte(BigDecimal a, BigDecimal b) {
        return nullToZero(a).compareTo(nullToZero(b)) >= 0;
    }

    public static boolean isPositive(BigDecimal a) {
        return nullToZero(a).signum() > 0;
    }
}
