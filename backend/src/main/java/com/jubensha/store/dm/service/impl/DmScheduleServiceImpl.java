package com.jubensha.store.dm.service.impl;

import com.jubensha.store.dm.service.DmScheduleService;
import com.jubensha.store.dm.service.DmScheduleConflictChecker;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.dm.dto.ScheduleCreateDTO;
import com.jubensha.store.dm.dto.ScheduleQueryDTO;
import com.jubensha.store.dm.entity.DmProfile;
import com.jubensha.store.dm.entity.DmSchedule;
import com.jubensha.store.dm.enums.ScheduleStatus;
import com.jubensha.store.dm.mapper.DmProfileMapper;
import com.jubensha.store.dm.mapper.DmScheduleMapper;
import com.jubensha.store.dm.vo.DmPerformanceVO;
import com.jubensha.store.dm.vo.ScheduleVO;
import com.jubensha.store.session.entity.PlaySession;
import com.jubensha.store.session.entity.TimeSlot;
import com.jubensha.store.session.mapper.PlaySessionMapper;
import com.jubensha.store.session.mapper.TimeSlotMapper;
import com.jubensha.store.session.service.SessionTimeResolver;
import com.jubensha.store.script.entity.Script;
import com.jubensha.store.script.mapper.ScriptMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * DM 排班服务：排班 CRUD + 冲突检测 + 绩效统计。
 *
 * <p>冲突检测使用 {@link DmScheduleConflictChecker} 的区间重叠算法，
 * 并在数据库层用 (dm_id, schedule_date, time_slot_id) 唯一索引兜底。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DmScheduleServiceImpl implements DmScheduleService {

    private final DmScheduleMapper dmScheduleMapper;
    private final DmProfileMapper dmProfileMapper;
    private final PlaySessionMapper playSessionMapper;
    private final TimeSlotMapper timeSlotMapper;
    private final ScriptMapper scriptMapper;
    private final SessionTimeResolver timeResolver;
    private final DmScheduleConflictChecker conflictChecker;
    private final com.jubensha.store.system.service.SystemConfigService configService;

    // ==================== 查询 ====================

    public PageResult<ScheduleVO> page(ScheduleQueryDTO query) {
        LambdaQueryWrapper<DmSchedule> wrapper = Wrappers.<DmSchedule>lambdaQuery()
                .eq(query.getDmId() != null, DmSchedule::getDmId, query.getDmId())
                .eq(query.getDate() != null, DmSchedule::getScheduleDate, query.getDate())
                .ge(query.getStartDate() != null, DmSchedule::getScheduleDate, query.getStartDate())
                .le(query.getEndDate() != null, DmSchedule::getScheduleDate, query.getEndDate())
                .eq(query.getStatus() != null && !query.getStatus().isBlank(), DmSchedule::getStatus,
                        query.getStatus() == null ? null : ScheduleStatus.valueOf(query.getStatus().toUpperCase()))
                .orderByAsc(DmSchedule::getScheduleDate, DmSchedule::getTimeSlotId);
        // 默认日期升序（就近排班在前），显式传排序时才用分页排序
        Page<DmSchedule> page = (query.getSortBy() == null || query.getSortBy().isBlank())
                ? new Page<>(query.currentPage(), query.pageSize())
                : query.toPage(DmSchedule.class, "schedule_date");
        page = dmScheduleMapper.selectPage(page, wrapper);
        Map<Long, String> dmNames = dmNameMap(page.getRecords().stream().map(DmSchedule::getDmId).toList());
        Map<Long, String> slotNames = slotNameMap();
        Map<Long, PlaySession> sessions = sessionMap(page.getRecords().stream()
                .map(DmSchedule::getSessionId).filter(Objects::nonNull).toList());
        Map<Long, String> scriptNames = scriptNameMap(sessions.values().stream()
                .map(PlaySession::getScriptId).toList());
        return PageResult.of(page, schedule -> toVo(schedule, dmNames, slotNames, sessions, scriptNames));
    }

    /** 某个 DM 在指定日期区间的排班（周排班视图 / DM 端我的排班） */
    public List<ScheduleVO> range(Long dmId, LocalDate startDate, LocalDate endDate) {
        List<DmSchedule> list = dmScheduleMapper.selectList(Wrappers.<DmSchedule>lambdaQuery()
                .eq(dmId != null, DmSchedule::getDmId, dmId)
                .ge(startDate != null, DmSchedule::getScheduleDate, startDate)
                .le(endDate != null, DmSchedule::getScheduleDate, endDate == null ? null : endDate)
                .orderByAsc(DmSchedule::getScheduleDate, DmSchedule::getTimeSlotId));
        Map<Long, String> dmNames = dmNameMap(list.stream().map(DmSchedule::getDmId).toList());
        Map<Long, String> slotNames = slotNameMap();
        Map<Long, PlaySession> sessions = sessionMap(list.stream()
                .map(DmSchedule::getSessionId).filter(Objects::nonNull).toList());
        Map<Long, String> scriptNames = scriptNameMap(sessions.values().stream()
                .map(PlaySession::getScriptId).toList());
        return list.stream().map(s -> toVo(s, dmNames, slotNames, sessions, scriptNames)).toList();
    }

    // ==================== 排班 ====================

    /**
     * 新增排班。冲突时抛出 50002 并在消息中给出冲突的时段，前端据此高亮冲突单元格。
     */
    @Transactional(rollbackFor = Exception.class)
    public ScheduleVO create(ScheduleCreateDTO dto, Long operatorId) {
        DmProfile dm = requireDm(dto.getDmId());
        TimeSlot slot = timeResolver.requireSlot(dto.getTimeSlotId());
        LocalDateTime start = timeResolver.resolveStart(dto.getScheduleDate(), slot);
        // 排班时长默认取时段跨度（午夜场跨天）
        LocalDateTime end = resolveSlotEnd(start, slot);
        return saveSchedule(dm, dto.getScheduleDate(), dto.getTimeSlotId(), start, end,
                dto.getStatus() == null ? ScheduleStatus.FREE
                        : ScheduleStatus.valueOf(dto.getStatus().toUpperCase()),
                null, "MANUAL", dto.getRemark());
    }

    /**
     * 场次排班：为场次分配 DM 时间片。
     *
     * <p>若该 DM 在同日同时段已有一条 FREE（空闲）排班，直接把它升级为 ASSIGNED，
     * 而不是插入新行 —— 这样既符合门店"先把档期开出来、有单再派"的习惯，
     * 也不会撞上唯一索引 (dm_id, schedule_date, time_slot_id)。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public DmSchedule occupy(DmProfile dm, PlaySession session, String source, Long operatorId) {
        DmSchedule existing = dmScheduleMapper.selectOne(Wrappers.<DmSchedule>lambdaQuery()
                .eq(DmSchedule::getSessionId, session.getId()).last("limit 1"));
        if (existing != null) {
            return existing;
        }
        DmSchedule free = dmScheduleMapper.selectOne(Wrappers.<DmSchedule>lambdaQuery()
                .eq(DmSchedule::getDmId, dm.getId())
                .eq(DmSchedule::getScheduleDate, session.getSessionDate())
                .eq(DmSchedule::getTimeSlotId, session.getTimeSlotId())
                .eq(DmSchedule::getStatus, ScheduleStatus.FREE)
                .last("limit 1"));
        if (free != null) {
            int rest = restMinutesOf(dm);
            DmSchedule conflict = findConflict(dm.getId(), session.getStartTime(), session.getEndTime(),
                    free.getId(), rest);
            if (conflict != null) {
                throw new BizException(ErrorCode.DM_SCHEDULE_CONFLICT, conflictChecker.describe(conflict, rest));
            }
            free.setStartTime(session.getStartTime());
            free.setEndTime(session.getEndTime());
            free.setStatus(ScheduleStatus.ASSIGNED);
            free.setSessionId(session.getId());
            free.setSource(source);
            dmScheduleMapper.updateById(free);
            return free;
        }
        ScheduleVO vo = saveSchedule(dm, session.getSessionDate(), session.getTimeSlotId(),
                session.getStartTime(), session.getEndTime(), ScheduleStatus.ASSIGNED,
                session.getId(), source, null);
        return dmScheduleMapper.selectById(vo.getId());
    }

    private int restMinutesOf(DmProfile dm) {
        return dm.getRestMinutes() == null
                ? configService.getInt("dm.conflict.rest.minutes", 30) : dm.getRestMinutes();
    }

    private ScheduleVO saveSchedule(DmProfile dm, LocalDate date, Long timeSlotId, LocalDateTime start,
                                    LocalDateTime end, ScheduleStatus status, Long sessionId, String source,
                                    String remark) {
        int rest = restMinutesOf(dm);
        // 先做"同一天同一时段"的精确判重，给出比数据库唯一索引更友好的提示
        DmSchedule sameSlot = dmScheduleMapper.selectOne(Wrappers.<DmSchedule>lambdaQuery()
                .eq(DmSchedule::getDmId, dm.getId())
                .eq(DmSchedule::getScheduleDate, date)
                .eq(DmSchedule::getTimeSlotId, timeSlotId)
                .last("limit 1"));
        if (sameSlot != null) {
            throw new BizException(ErrorCode.DM_SCHEDULE_CONFLICT,
                    String.format("该 DM 在 %s 的该时段已有排班（%s - %s），不能重复排班",
                            date, sameSlot.getStartTime().toLocalTime(), sameSlot.getEndTime().toLocalTime()));
        }
        DmSchedule conflict = findConflict(dm.getId(), start, end, null, rest);
        if (conflict != null) {
            throw new BizException(ErrorCode.DM_SCHEDULE_CONFLICT, conflictChecker.describe(conflict, rest));
        }
        DmSchedule schedule = new DmSchedule();
        schedule.setDmId(dm.getId());
        schedule.setScheduleDate(date);
        schedule.setTimeSlotId(timeSlotId);
        schedule.setStartTime(start);
        schedule.setEndTime(end);
        schedule.setStatus(status);
        schedule.setSessionId(sessionId);
        schedule.setSource(source);
        schedule.setRemark(remark);
        dmScheduleMapper.insert(schedule);
        return toVo(dmScheduleMapper.selectById(schedule.getId()), dmNameMap(List.of(dm.getId())),
                slotNameMap(), sessionMap(sessionId == null ? List.of() : List.of(sessionId)),
                scriptNameMap(List.of()));
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long scheduleId) {
        DmSchedule schedule = dmScheduleMapper.selectById(scheduleId);
        if (schedule == null) {
            return;
        }
        if (schedule.getSessionId() != null) {
            throw new BizException(ErrorCode.DM_SCHEDULE_HAS_SESSION);
        }
        dmScheduleMapper.deleteById(scheduleId);
    }

    /** 释放场次占用的排班（场次取消时调用） */
    @Transactional(rollbackFor = Exception.class)
    public void releaseBySession(Long sessionId) {
        List<DmSchedule> schedules = dmScheduleMapper.selectList(Wrappers.<DmSchedule>lambdaQuery()
                .eq(DmSchedule::getSessionId, sessionId));
        for (DmSchedule schedule : schedules) {
            schedule.setStatus(ScheduleStatus.FREE);
            schedule.setSessionId(null);
            dmScheduleMapper.updateById(schedule);
        }
    }

    /**
     * 冲突检测：返回冲突的排班，无冲突返回 null。
     */
    public DmSchedule findConflict(Long dmId, LocalDateTime start, LocalDateTime end, Long excludeScheduleId, int rest) {
        LocalDateTime from = start.minusDays(1);
        LocalDateTime to = end.plusDays(1);
        // 与数据库唯一索引 (dm_id, schedule_date, time_slot_id) 语义保持一致：
        // 只要该 DM 已存在占用同一时间段/同一时段的排班（无论 FREE / ASSIGNED / LEAVE），一律判定冲突
        List<DmSchedule> existing = dmScheduleMapper.selectList(Wrappers.<DmSchedule>lambdaQuery()
                .eq(DmSchedule::getDmId, dmId)
                .ge(DmSchedule::getStartTime, from)
                .le(DmSchedule::getStartTime, to)
                .ne(excludeScheduleId != null, DmSchedule::getId, excludeScheduleId));
        return conflictChecker.findConflict(start, end, existing, rest).orElse(null);
    }

    /** 供 SessionService 复用的冲突判断（返回冲突描述或 null） */
    public String conflictReason(Long dmId, LocalDateTime start, LocalDateTime end) {
        DmProfile dm = requireDm(dmId);
        int rest = dm.getRestMinutes() == null
                ? configService.getInt("dm.conflict.rest.minutes", 30) : dm.getRestMinutes();
        DmSchedule conflict = findConflict(dmId, start, end, null, rest);
        return conflict == null ? null : conflictChecker.describe(conflict, rest);
    }

    // ==================== 绩效 ====================

    /**
     * DM 绩效统计（场次数、人次、评分、好评率、营收）。
     */
    public List<DmPerformanceVO> performance(LocalDateTime from, LocalDateTime to) {
        List<PlaySession> sessions = playSessionMapper.selectList(Wrappers.<PlaySession>lambdaQuery()
                .isNotNull(PlaySession::getDmId)
                .ge(from != null, PlaySession::getStartTime, from)
                .le(to != null, PlaySession::getStartTime, to)
                .ne(PlaySession::getStatus, com.jubensha.store.session.enums.SessionStatus.CANCELLED));
        Map<Long, List<PlaySession>> grouped = sessions.stream()
                .collect(Collectors.groupingBy(PlaySession::getDmId));
        List<DmProfile> profiles = dmProfileMapper.selectList(null);

        List<DmPerformanceVO> result = profiles.stream().map(dm -> {
            DmPerformanceVO vo = new DmPerformanceVO();
            vo.setDmId(dm.getId());
            vo.setStageName(dm.getStageName());
            vo.setAvatar(dm.getAvatar());
            vo.setLevel(dm.getLevel() == null ? null : dm.getLevel().getCode());
            vo.setLevelLabel(dm.getLevel() == null ? null : dm.getLevel().getLabel());
            vo.setAvgRating(dm.getRating());
            vo.setGoodRate(dm.getGoodRate());
            List<PlaySession> own = grouped.getOrDefault(dm.getId(), List.of());
            vo.setSessionCount(own.size());
            vo.setPlayerCount(own.stream().mapToInt(s -> s.getSeatSold() == null ? 0 : s.getSeatSold()).sum());
            vo.setRevenue(own.stream().map(s -> s.getRevenueAmount() == null ? BigDecimal.ZERO : s.getRevenueAmount())
                    .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP));
            int seatTotal = own.stream().mapToInt(s -> s.getSeatTotal() == null ? 0 : s.getSeatTotal()).sum();
            vo.setLoadRate(seatTotal == 0 ? BigDecimal.ZERO
                    : BigDecimal.valueOf(vo.getPlayerCount() * 100.0 / seatTotal).setScale(2, RoundingMode.HALF_UP));
            return vo;
        }).sorted(Comparator.comparing(DmPerformanceVO::getSessionCount,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(DmPerformanceVO::getAvgRating,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());

        for (int i = 0; i < result.size(); i++) {
            result.get(i).setRank(i + 1);
        }
        return result;
    }

    // ==================== 工具 ====================

    public DmProfile requireDm(Long dmId) {
        DmProfile dm = dmProfileMapper.selectById(dmId);
        if (dm == null) {
            throw new BizException(ErrorCode.DM_NOT_FOUND);
        }
        return dm;
    }

    private LocalDateTime resolveSlotEnd(LocalDateTime start, TimeSlot slot) {
        LocalDateTime end = LocalDateTime.of(start.toLocalDate(), slot.getEndTime());
        if (slot.getCrossDay() != null && slot.getCrossDay() == 1 || end.isBefore(start) || end.isEqual(start)) {
            end = end.plusDays(1);
        }
        return end;
    }

    private Map<Long, String> dmNameMap(List<Long> dmIds) {
        if (dmIds == null || dmIds.isEmpty()) {
            return Map.of();
        }
        return dmProfileMapper.selectBatchIds(dmIds.stream().distinct().toList()).stream()
                .collect(Collectors.toMap(DmProfile::getId, DmProfile::getStageName, (a, b) -> a));
    }

    private Map<Long, String> slotNameMap() {
        return timeSlotMapper.selectList(null).stream()
                .collect(Collectors.toMap(TimeSlot::getId, TimeSlot::getName, (a, b) -> a));
    }

    private Map<Long, PlaySession> sessionMap(List<Long> sessionIds) {
        if (sessionIds == null || sessionIds.isEmpty()) {
            return Map.of();
        }
        return playSessionMapper.selectBatchIds(sessionIds.stream().distinct().toList()).stream()
                .collect(Collectors.toMap(PlaySession::getId, Function.identity(), (a, b) -> a));
    }

    private Map<Long, String> scriptNameMap(List<Long> scriptIds) {
        if (scriptIds == null || scriptIds.isEmpty()) {
            return Map.of();
        }
        return scriptMapper.selectBatchIds(scriptIds.stream().distinct().toList()).stream()
                .collect(Collectors.toMap(Script::getId, Script::getName, (a, b) -> a));
    }

    private ScheduleVO toVo(DmSchedule schedule, Map<Long, String> dmNames, Map<Long, String> slotNames,
                            Map<Long, PlaySession> sessions, Map<Long, String> scriptNames) {
        ScheduleVO vo = new ScheduleVO();
        vo.setId(schedule.getId());
        vo.setDmId(schedule.getDmId());
        vo.setDmStageName(dmNames.get(schedule.getDmId()));
        vo.setScheduleDate(schedule.getScheduleDate());
        vo.setTimeSlotId(schedule.getTimeSlotId());
        vo.setTimeSlotName(slotNames.get(schedule.getTimeSlotId()));
        vo.setStartTime(schedule.getStartTime());
        vo.setEndTime(schedule.getEndTime());
        vo.setStatus(schedule.getStatus() == null ? null : schedule.getStatus().getCode());
        vo.setStatusLabel(schedule.getStatus() == null ? null : schedule.getStatus().getLabel());
        vo.setSessionId(schedule.getSessionId());
        vo.setSource(schedule.getSource());
        vo.setRemark(schedule.getRemark());
        PlaySession session = schedule.getSessionId() == null ? null : sessions.get(schedule.getSessionId());
        if (session != null) {
            vo.setSessionNo(session.getSessionNo());
            vo.setScriptName(scriptNames.get(session.getScriptId()));
        }
        return vo;
    }
}
