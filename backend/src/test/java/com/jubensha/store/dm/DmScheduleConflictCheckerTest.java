package com.jubensha.store.dm;

import com.jubensha.store.dm.entity.DmSchedule;
import com.jubensha.store.dm.service.DmScheduleConflictChecker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * DM 排班冲突检测单测：区间重叠 + 休息间隔 + 跨天午夜场。
 */
@DisplayName("DM 排班冲突检测")
class DmScheduleConflictCheckerTest {

    private final DmScheduleConflictChecker checker = new DmScheduleConflictChecker();
    private static final LocalDate DAY = LocalDate.of(2026, 3, 1);

    private DmSchedule schedule(LocalDateTime start, LocalDateTime end) {
        DmSchedule schedule = new DmSchedule();
        schedule.setStartTime(start);
        schedule.setEndTime(end);
        return schedule;
    }

    @Test
    @DisplayName("完全重叠 -> 冲突")
    void fullyOverlapped() {
        List<DmSchedule> existing = List.of(schedule(DAY.atTime(19, 0), DAY.atTime(23, 0)));
        Optional<DmSchedule> conflict = checker.findConflict(DAY.atTime(19, 0), DAY.atTime(23, 0), existing, 30);
        assertThat(conflict).isPresent();
    }

    @Test
    @DisplayName("部分重叠 -> 冲突")
    void partiallyOverlapped() {
        List<DmSchedule> existing = List.of(schedule(DAY.atTime(19, 0), DAY.atTime(23, 0)));
        assertThat(checker.findConflict(DAY.atTime(22, 30), DAY.atTime(23, 30).plusMinutes(30), existing, 30))
                .isPresent();
    }

    @Test
    @DisplayName("中间插入且休息不足 -> 冲突")
    void notEnoughRest() {
        List<DmSchedule> existing = List.of(schedule(DAY.atTime(14, 0), DAY.atTime(18, 0)));
        // 18:05 开始，休息仅 5 分钟，小于要求的 30 分钟
        assertThat(checker.findConflict(DAY.atTime(18, 5), DAY.atTime(22, 0), existing, 30)).isPresent();
    }

    @Test
    @DisplayName("休息间隔满足 -> 不冲突")
    void enoughRest() {
        List<DmSchedule> existing = List.of(schedule(DAY.atTime(14, 0), DAY.atTime(18, 0)));
        assertThat(checker.findConflict(DAY.atTime(18, 30), DAY.atTime(22, 0), existing, 30)).isEmpty();
    }

    @Test
    @DisplayName("跨天午夜场：23:15 开场休息不足会冲突，23:30 开场刚好满足 30 分钟休息")
    void crossDay() {
        List<DmSchedule> existing = List.of(schedule(DAY.atTime(19, 0), DAY.atTime(23, 0)));
        LocalDateTime midnightEnd = DAY.plusDays(1).atTime(3, 30);
        // 23:15 开场，与前一场结束仅间隔 15 分钟 < 30 分钟要求 -> 冲突
        assertThat(checker.findConflict(DAY.atTime(23, 15), midnightEnd, existing, 30)).isPresent();
        // 23:30 开场，间隔 30 分钟 -> 恰好满足
        assertThat(checker.findConflict(DAY.atTime(23, 30), midnightEnd, existing, 30)).isEmpty();
        // 次日凌晨的排班与前一天晚场不冲突
        assertThat(checker.findConflict(DAY.plusDays(1).atTime(4, 0), DAY.plusDays(1).atTime(8, 0), existing, 30))
                .isEmpty();
    }

    @Test
    @DisplayName("空排班 -> 不冲突")
    void emptySchedule() {
        assertThat(checker.findConflict(DAY.atTime(19, 0), DAY.atTime(23, 0), List.of(), 30)).isEmpty();
        assertThat(checker.findConflict(DAY.atTime(19, 0), DAY.atTime(23, 0), null, 30)).isEmpty();
    }

    @Test
    @DisplayName("冲突文案包含时长与休息间隔要求")
    void describeMessage() {
        DmSchedule conflict = schedule(DAY.atTime(19, 0), DAY.atTime(23, 0));
        String message = checker.describe(conflict, 30);
        assertThat(message).contains("19:00").contains("23:00").contains("240").contains("30");
    }
}
