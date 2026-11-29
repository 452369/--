package com.jubensha.store.session.service;

import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.session.entity.TimeSlot;
import com.jubensha.store.session.mapper.TimeSlotMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 场次时间解析器。
 *
 * <p>统一「日期 + 时段 + 剧本时长」到「开始/结束时间」的换算，避免各服务各自拼接时间字符串。</p>
 * <p>结束时间口径：开始时间 + 剧本时长（分钟），因此加时场、超长本都能自然表达；
 * 营业时段仅决定「几点开场」。</p>
 */
@Component
@RequiredArgsConstructor
public class SessionTimeResolver {

    private final TimeSlotMapper timeSlotMapper;

    /** 按 ID 获取时段，不存在则抛业务异常 */
    public TimeSlot requireSlot(Long timeSlotId) {
        TimeSlot slot = timeSlotMapper.selectById(timeSlotId);
        if (slot == null || (slot.getStatus() != null && slot.getStatus() == 0)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "营业时段不存在或已停用");
        }
        return slot;
    }

    /** 开始时间 = 日期 + 时段开始时间 */
    public LocalDateTime resolveStart(LocalDate date, TimeSlot slot) {
        LocalTime start = slot.getStartTime();
        return LocalDateTime.of(date, start);
    }

    /** 结束时间 = 开始时间 + 时长 */
    public LocalDateTime resolveEnd(LocalDateTime start, Integer durationMinutes) {
        int minutes = durationMinutes == null || durationMinutes <= 0 ? 180 : durationMinutes;
        return start.plusMinutes(minutes);
    }

    /** 便捷方法：一次性解析出开始/结束时间 */
    public LocalDateTime[] resolve(LocalDate date, TimeSlot slot, Integer durationMinutes) {
        LocalDateTime start = resolveStart(date, slot);
        return new LocalDateTime[]{start, resolveEnd(start, durationMinutes)};
    }
}
