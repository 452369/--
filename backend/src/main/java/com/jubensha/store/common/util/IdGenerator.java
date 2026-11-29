package com.jubensha.store.common.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 业务单号生成器。
 * <p>格式：前缀 + yyyyMMddHHmmss + 3 位循环序列 + 3 位随机数。
 * 单号不承担唯一性保证（数据库唯一索引才是最终防线），但碰撞概率极低且可读性好。</p>
 */
public final class IdGenerator {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final AtomicInteger SEQUENCE = new AtomicInteger(0);

    public static final String ORDER = "OD";
    public static final String GROUP = "PG";
    public static final String SESSION = "SS";
    public static final String PAYMENT = "PAY";
    public static final String REFUND = "RF";
    public static final String COUPON = "MC";
    public static final String BALANCE_FLOW = "BF";
    public static final String POINTS_FLOW = "PF";
    public static final String CARPOOL = "CP";
    public static final String MEMBER = "M";

    private IdGenerator() {
    }

    public static String next(String prefix) {
        String time = LocalDateTime.now().format(FORMATTER);
        int seq = SEQUENCE.updateAndGet(v -> v >= 999 ? 0 : v + 1);
        int random = ThreadLocalRandom.current().nextInt(100, 1000);
        return prefix + time + String.format("%03d", seq) + random;
    }

    /** 流程流水号：前缀 + 时间戳 + 随机（不要求可读序列） */
    public static String flow(String prefix) {
        return prefix + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(1000, 9999);
    }
}
