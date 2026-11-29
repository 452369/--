package com.jubensha.store.dm.service;

import com.jubensha.store.dm.entity.DmSchedule;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * DM 排班冲突检测器（纯函数，可独立单测）。
 *
 * <p>算法：把每条已有排班视为闭区间 [start, end]，两条排班冲突的充要条件是</p>
 * <pre>
 *   newStart &lt; existEnd + restMinutes &amp;&amp; newEnd + restMinutes &gt; existStart
 * </pre>
 * <p>相比「同日期 + 同时段」的粗粒度判断，该算法：</p>
 * <ul>
 *   <li>支持跨天午夜场（时间已带日期，天然可比）；</li>
 *   <li>支持可配置的场间休息间隔（防止 DM 连轴转）；</li>
 *   <li>支持不同时段的实际时长不一致（如加时场）。</li>
 * </ul>
 */
@Component
public class DmScheduleConflictChecker {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    /**
     * 查找冲突的排班。
     *
     * @param newStart     新排班开始时间
     * @param newEnd       新排班结束时间
     * @param existing     该 DM 在相关日期内的已有排班
     * @param restMinutes  最小休息间隔（分钟）
     * @return 冲突描述；无冲突返回 {@link Optional#empty()}
     */
    public Optional<DmSchedule> findConflict(LocalDateTime newStart, LocalDateTime newEnd,
                                             List<DmSchedule> existing, int restMinutes) {
        if (existing == null || existing.isEmpty()) {
            return Optional.empty();
        }
        LocalDateTime newStartWithRest = newStart.minusMinutes(restMinutes);
        LocalDateTime newEndWithRest = newEnd.plusMinutes(restMinutes);
        for (DmSchedule schedule : existing) {
            if (schedule.getStartTime() == null || schedule.getEndTime() == null) {
                continue;
            }
            boolean overlap = newStartWithRest.isBefore(schedule.getEndTime())
                    && newEndWithRest.isAfter(schedule.getStartTime());
            if (overlap) {
                return Optional.of(schedule);
            }
        }
        return Optional.empty();
    }

    /** 生成给前端看的冲突文案 */
    public String describe(DmSchedule conflict, int restMinutes) {
        String range = conflict.getStartTime().format(TIME) + " - " + conflict.getEndTime().format(TIME);
        long minutes = Duration.between(conflict.getStartTime(), conflict.getEndTime()).toMinutes();
        return String.format("该 DM 在 %s 已有排班（时长 %d 分钟，场间休息要求 %d 分钟），请调整时段或改派其他 DM",
                range, minutes, restMinutes);
    }

    /** 判断两个区间是否需要休息间隔（供批量排班校验使用） */
    public boolean hasEnoughRest(LocalDateTime prevEnd, LocalDateTime nextStart, int restMinutes) {
        return prevEnd == null || nextStart == null
                || !nextStart.isBefore(prevEnd.plusMinutes(restMinutes));
    }
}
