package com.jubensha.store.session.service.impl;

import com.jubensha.store.session.service.SessionService;
import com.jubensha.store.session.service.SessionTimeResolver;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.common.util.IdGenerator;
import com.jubensha.store.common.util.JsonUtils;
import com.jubensha.store.common.util.MoneyUtils;
import com.jubensha.store.dm.entity.DmProfile;
import com.jubensha.store.dm.enums.DmWorkStatus;
import com.jubensha.store.dm.mapper.DmProfileMapper;
import com.jubensha.store.dm.service.DmScheduleService;
import com.jubensha.store.group.entity.ScriptGroup;
import com.jubensha.store.order.entity.Order;
import com.jubensha.store.order.entity.OrderPlayer;
import com.jubensha.store.order.enums.OrderStatus;
import com.jubensha.store.order.mapper.OrderMapper;
import com.jubensha.store.order.mapper.OrderPlayerMapper;
import com.jubensha.store.order.service.OrderService;
import com.jubensha.store.order.vo.OrderVO;
import com.jubensha.store.script.entity.Script;
import com.jubensha.store.script.enums.ScriptCategory;
import com.jubensha.store.script.mapper.ScriptMapper;
import com.jubensha.store.script.service.ScriptService;
import com.jubensha.store.session.dto.AssignDmDTO;
import com.jubensha.store.session.dto.SessionCreateDTO;
import com.jubensha.store.session.dto.SessionQueryDTO;
import com.jubensha.store.session.entity.PlaySession;
import com.jubensha.store.session.entity.Room;
import com.jubensha.store.session.entity.TimeSlot;
import com.jubensha.store.session.enums.SessionEvent;
import com.jubensha.store.session.enums.SessionStatus;
import com.jubensha.store.session.mapper.PlaySessionMapper;
import com.jubensha.store.session.mapper.RoomMapper;
import com.jubensha.store.session.mapper.TimeSlotMapper;
import com.jubensha.store.session.statemachine.SessionStateMachine;
import com.jubensha.store.session.vo.DmCandidateVO;
import com.jubensha.store.session.vo.SessionDetailVO;
import com.jubensha.store.session.vo.SessionVO;
import com.jubensha.store.system.enums.MessageType;
import com.jubensha.store.system.service.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 场次服务：场次生成、DM 排期（含冲突检测与自动推荐）、核销、结场。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SessionServiceImpl implements SessionService {

    private final PlaySessionMapper playSessionMapper;
    private final RoomMapper roomMapper;
    private final TimeSlotMapper timeSlotMapper;
    private final DmProfileMapper dmProfileMapper;
    private final OrderMapper orderMapper;
    private final OrderPlayerMapper orderPlayerMapper;
    private final ScriptMapper scriptMapper;
    private final ScriptService scriptService;
    private final OrderService orderService;
    private final DmScheduleService dmScheduleService;
    private final SessionTimeResolver timeResolver;
    private final SessionStateMachine sessionStateMachine;
    private final MessageService messageService;
    private final com.jubensha.store.system.service.SystemConfigService configService;

    // ==================== 查询 ====================

    public PageResult<SessionVO> page(SessionQueryDTO query) {
        LambdaQueryWrapper<PlaySession> wrapper = Wrappers.<PlaySession>lambdaQuery()
                .eq(query.getDate() != null, PlaySession::getSessionDate, query.getDate())
                .ge(query.getStartDate() != null, PlaySession::getSessionDate, query.getStartDate())
                .le(query.getEndDate() != null, PlaySession::getSessionDate, query.getEndDate())
                .eq(query.getStatus() != null && !query.getStatus().isBlank(), PlaySession::getStatus,
                        query.getStatus() == null ? null : SessionStatus.valueOf(query.getStatus().toUpperCase()))
                .eq(query.getDmId() != null, PlaySession::getDmId, query.getDmId())
                .eq(query.getScriptId() != null, PlaySession::getScriptId, query.getScriptId())
                .eq(query.getRoomId() != null, PlaySession::getRoomId, query.getRoomId());
        boolean explicitScope = (query.getStatus() != null && !query.getStatus().isBlank())
                || query.getDate() != null || query.getStartDate() != null || query.getEndDate() != null;
        if (!explicitScope) {
            // 默认只看未开场的场次；查历史请显式带状态或日期区间
            wrapper.ge(PlaySession::getStartTime, LocalDateTime.now());
        }
        // 默认开场时间升序（最近场次在前）；显式传排序时以传参为准
        Page<PlaySession> page;
        if (query.getSortBy() == null || query.getSortBy().isBlank()) {
            page = new Page<>(query.currentPage(), query.pageSize());
            page.addOrder(com.baomidou.mybatisplus.core.metadata.OrderItem.asc("start_time"));
        } else {
            page = query.toPage(PlaySession.class, "start_time");
        }
        page = playSessionMapper.selectPage(page, wrapper);
        Map<Long, String> slotNames = slotNameMap();
        Map<Long, String> roomNames = roomNameMap();
        Map<Long, DmProfile> dms = dmMap(page.getRecords().stream().map(PlaySession::getDmId)
                .filter(Objects::nonNull).toList());
        Map<Long, Script> scripts = scriptMap(page.getRecords().stream().map(PlaySession::getScriptId).toList());
        return PageResult.of(page, session -> toVo(session, scripts, slotNames, roomNames, dms));
    }

    public SessionDetailVO detail(Long id) {
        PlaySession session = require(id);
        SessionDetailVO vo = new SessionDetailVO();
        org.springframework.beans.BeanUtils.copyProperties(
                toVo(session, scriptMap(List.of(session.getScriptId())), slotNameMap(), roomNameMap(),
                        dmMap(session.getDmId() == null ? List.of() : List.of(session.getDmId()))), vo);
        List<Order> orders = orderMapper.selectList(Wrappers.<Order>lambdaQuery()
                .eq(Order::getSessionId, id)
                .ne(Order::getStatus, OrderStatus.CANCELLED)
                .orderByAsc(Order::getId));
        vo.setOrderCount(orders.size());
        vo.setRefundAmount(orders.stream()
                .map(o -> MoneyUtils.nullToZero(o.getRefundAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        List<String> playerNames = new ArrayList<>();
        if (!orders.isEmpty()) {
            orderPlayerMapper.selectList(Wrappers.<OrderPlayer>lambdaQuery()
                            .in(OrderPlayer::getOrderId, orders.stream().map(Order::getId).toList()))
                    .forEach(player -> playerNames.add(player.getPlayerName()));
        }
        vo.setPlayerNames(playerNames);
        return vo;
    }

    // ==================== 场次生成 ====================

    /** 拼局成团/锁局后生成场次 */
    @Transactional(rollbackFor = Exception.class)
    public PlaySession createFromGroup(ScriptGroup group, Script script) {
        if (group.getSessionId() != null) {
            return playSessionMapper.selectById(group.getSessionId());
        }
        PlaySession session = buildSession(script, group.getGroupDate(), group.getTimeSlotId(),
                group.getRoomId(), group.getStartTime(), group.getEndTime(), group.getNeedPlayers());
        session.setGroupId(group.getId());
        session.setRemark("拼局 " + group.getGroupNo() + " 自动生成");
        playSessionMapper.insert(session);
        log.info("拼局 {} 生成场次 {}", group.getGroupNo(), session.getSessionNo());
        return session;
    }

    /** 散客开台：建场次并生成一张散客订单 */
    @Transactional(rollbackFor = Exception.class)
    public Long createWalkIn(SessionCreateDTO dto, Long operatorId) {
        Script script = scriptService.requireBookable(dto.getScriptId());
        TimeSlot slot = timeResolver.requireSlot(dto.getTimeSlotId());
        LocalDateTime start = timeResolver.resolveStart(dto.getSessionDate(), slot);
        LocalDateTime end = timeResolver.resolveEnd(start, script.getDurationMinutes());

        // 开台座位数：未传或非法时按 6 人兜底，避免拆箱 NPE
        int playerCount = dto.getPlayerCount() == null || dto.getPlayerCount() <= 0 ? 6 : dto.getPlayerCount();
        PlaySession session = buildSession(script, dto.getSessionDate(), dto.getTimeSlotId(),
                dto.getRoomId(), start, end, playerCount);
        session.setRemark(dto.getRemark());
        playSessionMapper.insert(session);

        if (dto.getDmId() != null) {
            assignDmInternal(session, dto.getDmId(), operatorId, "MANUAL");
        }
        com.jubensha.store.order.dto.OrderCreateDTO orderDto = new com.jubensha.store.order.dto.OrderCreateDTO();
        orderDto.setScriptId(dto.getScriptId());
        orderDto.setSessionId(session.getId());
        orderDto.setOrderType("WALK_IN");
        orderDto.setPlayerCount(playerCount);
        orderDto.setContactName(dto.getContactName());
        orderDto.setContactPhone(dto.getContactPhone());
        orderDto.setRemark("散客开台");
        orderService.create(orderDto, operatorId);
        return session.getId();
    }

    private PlaySession buildSession(Script script, LocalDate date, Long timeSlotId, Long roomId,
                                     LocalDateTime start, LocalDateTime end, int seatTotal) {
        PlaySession session = new PlaySession();
        session.setSessionNo(IdGenerator.next(IdGenerator.SESSION));
        session.setScriptId(script.getId());
        session.setRoomId(roomId);
        session.setSessionDate(date);
        session.setTimeSlotId(timeSlotId);
        session.setStartTime(start);
        session.setEndTime(end);
        int capacity = seatTotal;
        if (roomId != null) {
            Room room = roomMapper.selectById(roomId);
            if (room != null) {
                capacity = Math.min(seatTotal, room.getCapacity());
            }
        }
        session.setSeatTotal(capacity);
        session.setSeatSold(0);
        session.setStatus(SessionStatus.CONFIRMED);
        session.setRevenueAmount(MoneyUtils.ZERO);
        return session;
    }

    // ==================== DM 排期 ====================

    /**
     * 为场次安排 DM：先做冲突检测（不通过直接 50002），通过后写场次与排班。
     */
    @Transactional(rollbackFor = Exception.class)
    public SessionVO assignDm(Long sessionId, AssignDmDTO dto, Long operatorId) {
        PlaySession session = require(sessionId);
        if (session.getStatus() == SessionStatus.FINISHED || session.getStatus() == SessionStatus.CANCELLED) {
            throw new BizException(ErrorCode.GROUP_STATUS_ILLEGAL, "已完成/已取消的场次不能调整 DM");
        }
        assignDmInternal(session, dto.getDmId(), operatorId, "MANUAL");
        return toVo(require(sessionId), scriptMap(List.of(session.getScriptId())), slotNameMap(), roomNameMap(),
                dmMap(List.of(dto.getDmId())));
    }

    private void assignDmInternal(PlaySession session, Long dmId, Long operatorId, String source) {
        DmProfile dm = dmScheduleService.requireDm(dmId);
        if (dm.getWorkStatus() == DmWorkStatus.LEAVE) {
            throw new BizException(ErrorCode.DM_ON_LEAVE);
        }
        // 换 DM 时先释放原排班
        if (session.getDmId() != null && !session.getDmId().equals(dmId)) {
            dmScheduleService.releaseBySession(session.getId());
        }
        String conflict = dmScheduleService.conflictReason(dmId, session.getStartTime(), session.getEndTime());
        if (conflict != null) {
            throw new BizException(ErrorCode.DM_SCHEDULE_CONFLICT, conflict);
        }
        session.setDmId(dmId);
        playSessionMapper.updateById(session);
        dmScheduleService.occupy(dm, session, source, operatorId);
        messageService.send(dm.getUserId(), MessageType.SESSION_REMIND, "新的带本安排",
                "你在 " + session.getStartTime() + " 有一场带本安排，请提前准备。", session.getId());
    }

    /**
     * 可用 DM 推荐：无冲突 + 题材匹配 + 评分/负载综合排序。
     */
    public List<DmCandidateVO> availableDms(Long sessionId) {
        PlaySession session = require(sessionId);
        Script script = scriptMapper.selectById(session.getScriptId());
        String category = script == null || script.getCategory() == null
                ? null : script.getCategory().getCode();
        LocalDateTime start = session.getStartTime();
        LocalDateTime end = session.getEndTime();

        List<DmProfile> dms = dmProfileMapper.selectList(Wrappers.<DmProfile>lambdaQuery()
                .ne(DmProfile::getWorkStatus, DmWorkStatus.LEAVE));
        List<DmCandidateVO> result = new ArrayList<>();
        for (DmProfile dm : dms) {
            DmCandidateVO vo = new DmCandidateVO();
            vo.setDmId(dm.getId());
            vo.setStageName(dm.getStageName());
            vo.setAvatar(dm.getAvatar());
            vo.setRating(dm.getRating());
            vo.setTotalSessions(dm.getTotalSessions());
            vo.setGoodRate(dm.getGoodRate());
            if (dm.getLevel() != null) {
                vo.setLevel(dm.getLevel().getCode());
                vo.setLevelLabel(dm.getLevel().getLabel());
            }
            List<String> genres = JsonUtils.parseStringList(dm.getGoodGenres());
            vo.setGoodGenres(genres);
            boolean genreMatched = category != null && genres.stream().anyMatch(g -> g.equalsIgnoreCase(category));
            vo.setGenreMatched(genreMatched);

            int rest = dm.getRestMinutes() == null
                    ? configService.getInt("dm.conflict.rest.minutes", 30) : dm.getRestMinutes();
            var conflict = dmScheduleService.findConflict(dm.getId(), start, end, null, rest);
            vo.setConflict(conflict != null);
            vo.setConflictReason(conflict == null ? null
                    : "该 DM 在 " + conflict.getStartTime().toLocalTime() + "-" + conflict.getEndTime().toLocalTime()
                            + " 已有排班");

            BigDecimal score = BigDecimal.ZERO;
            if (genreMatched) {
                score = score.add(new BigDecimal("40"));
            }
            score = score.add(dm.getRating() == null ? BigDecimal.ZERO
                    : dm.getRating().multiply(new BigDecimal("8")));
            int sessions = dm.getTotalSessions() == null ? 0 : dm.getTotalSessions();
            score = score.add(BigDecimal.valueOf(Math.min(sessions, 50) * 0.2));
            if (vo.getConflict()) {
                score = score.subtract(new BigDecimal("100"));
            }
            vo.setRecommendScore(score.setScale(2, RoundingMode.HALF_UP));
            result.add(vo);
        }
        result.sort(Comparator.comparing(DmCandidateVO::getConflict)
                .thenComparing(Comparator.comparing(DmCandidateVO::getRecommendScore).reversed()));
        return result;
    }

    // ==================== 状态流转 ====================

    @Transactional(rollbackFor = Exception.class)
    public void checkin(Long sessionId) {
        PlaySession session = require(sessionId);
        session.setStatus(sessionStateMachine.fire(session.getStatus(), SessionEvent.START));
        session.setCheckedInAt(LocalDateTime.now());
        playSessionMapper.updateById(session);
    }

    /** 结场：完成订单、回写剧本销量与 DM 绩效 */
    @Transactional(rollbackFor = Exception.class)
    public void finish(Long sessionId) {
        PlaySession session = require(sessionId);
        session.setStatus(sessionStateMachine.fire(session.getStatus(), SessionEvent.FINISH));
        session.setFinishedAt(LocalDateTime.now());
        playSessionMapper.updateById(session);

        int completed = orderService.completeBySession(sessionId);
        scriptService.increaseSales(session.getScriptId(),
                session.getSeatSold() == null ? 0 : session.getSeatSold(),
                MoneyUtils.nullToZero(session.getRevenueAmount()));
        if (session.getDmId() != null) {
            dmScheduleService.performance(LocalDateTime.now().minusDays(1), LocalDateTime.now());
        }
        log.info("场次结场 sessionNo={} 完成订单 {} 笔", session.getSessionNo(), completed);
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long sessionId, String reason) {
        PlaySession session = require(sessionId);
        session.setStatus(sessionStateMachine.fire(session.getStatus(), SessionEvent.CANCEL));
        session.setRemark(reason);
        playSessionMapper.updateById(session);
        dmScheduleService.releaseBySession(sessionId);
        var paidOrderIds = orderMapper.selectList(Wrappers.<Order>lambdaQuery()
                        .eq(Order::getSessionId, sessionId)
                        .eq(Order::getStatus, OrderStatus.PAID))
                .stream().map(Order::getId).toList();
        // 退款必须在场次状态提交后执行，否则退款异常会把当前事务标记为 rollback-only
        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                new org.springframework.transaction.support.TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        paidOrderIds.forEach(id -> {
                            try {
                                com.jubensha.store.order.dto.RefundDTO dto =
                                        new com.jubensha.store.order.dto.RefundDTO();
                                dto.setReason("场次取消：" + reason);
                                orderService.refund(id, dto, null, true);
                            } catch (Exception e) {
                                log.error("场次取消退款失败 orderId={}", id, e);
                            }
                        });
                    }
                });
    }

    // ==================== 工具 ====================

    public PlaySession require(Long id) {
        PlaySession session = playSessionMapper.selectById(id);
        if (session == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "场次不存在");
        }
        return session;
    }

    public List<TimeSlot> enabledSlots() {
        return timeSlotMapper.selectList(Wrappers.<TimeSlot>lambdaQuery()
                .eq(TimeSlot::getStatus, 1).orderByAsc(TimeSlot::getSort));
    }

    public List<Room> enabledRooms() {
        // status: 0 停用 / 1 启用 / 2 维护中（与 op_room.status 的 TINYINT 语义一致）
        return roomMapper.selectList(Wrappers.<Room>lambdaQuery()
                .eq(Room::getStatus, 1)
                .orderByAsc(Room::getId));
    }

    private Map<Long, String> slotNameMap() {
        return timeSlotMapper.selectList(null).stream()
                .collect(Collectors.toMap(TimeSlot::getId, TimeSlot::getName, (a, b) -> a));
    }

    private Map<Long, String> roomNameMap() {
        return roomMapper.selectList(null).stream()
                .collect(Collectors.toMap(Room::getId, Room::getName, (a, b) -> a));
    }

    private Map<Long, DmProfile> dmMap(List<Long> dmIds) {
        if (dmIds == null || dmIds.isEmpty()) {
            // 不能用 Map.of()：不可变空 Map 的 get(null) 会抛 NPE，
            // 而散客开台未派 DM 时 session.dmId 为 null，toVo 会以 null 键查此 Map
            return new java.util.HashMap<>();
        }
        return dmProfileMapper.selectBatchIds(dmIds.stream().distinct().toList()).stream()
                .collect(Collectors.toMap(DmProfile::getId, Function.identity(), (a, b) -> a));
    }

    private Map<Long, Script> scriptMap(List<Long> scriptIds) {
        if (scriptIds == null || scriptIds.isEmpty()) {
            // 同 dmMap：避免 get(null) NPE
            return new java.util.HashMap<>();
        }
        return scriptMapper.selectBatchIds(scriptIds.stream().distinct().toList()).stream()
                .collect(Collectors.toMap(Script::getId, Function.identity(), (a, b) -> a));
    }

    private SessionVO toVo(PlaySession session, Map<Long, Script> scripts, Map<Long, String> slotNames,
                           Map<Long, String> roomNames, Map<Long, DmProfile> dms) {
        SessionVO vo = new SessionVO();
        vo.setId(session.getId());
        vo.setSessionNo(session.getSessionNo());
        vo.setScriptId(session.getScriptId());
        vo.setGroupId(session.getGroupId());
        vo.setRoomId(session.getRoomId());
        vo.setRoomName(roomNames.get(session.getRoomId()));
        vo.setDmId(session.getDmId());
        vo.setSessionDate(session.getSessionDate());
        vo.setTimeSlotId(session.getTimeSlotId());
        vo.setTimeSlotName(slotNames.get(session.getTimeSlotId()));
        vo.setStartTime(session.getStartTime());
        vo.setEndTime(session.getEndTime());
        vo.setSeatTotal(session.getSeatTotal());
        vo.setSeatSold(session.getSeatSold());
        int total = session.getSeatTotal() == null ? 0 : session.getSeatTotal();
        int sold = session.getSeatSold() == null ? 0 : session.getSeatSold();
        vo.setOccupancyRate(total == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(sold * 100.0 / total).setScale(2, RoundingMode.HALF_UP));
        vo.setStatus(session.getStatus() == null ? null : session.getStatus().getCode());
        vo.setStatusLabel(session.getStatus() == null ? null : session.getStatus().getLabel());
        vo.setRevenueAmount(session.getRevenueAmount());
        vo.setCheckedInAt(session.getCheckedInAt());
        vo.setFinishedAt(session.getFinishedAt());
        vo.setRemark(session.getRemark());
        Script script = scripts.get(session.getScriptId());
        if (script != null) {
            vo.setScriptName(script.getName());
            vo.setScriptCover(script.getCover());
            vo.setCategory(script.getCategory() == null ? null : script.getCategory().getCode());
            vo.setCategoryLabel(script.getCategory() == null ? null : script.getCategory().getLabel());
        }
        DmProfile dm = dms.get(session.getDmId());
        if (dm != null) {
            vo.setDmName(dm.getStageName());
            vo.setDmAvatar(dm.getAvatar());
        }
        return vo;
    }
}
