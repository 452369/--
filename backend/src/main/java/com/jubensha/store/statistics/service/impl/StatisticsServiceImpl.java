package com.jubensha.store.statistics.service.impl;

import com.jubensha.store.statistics.service.StatisticsService;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.jubensha.store.common.util.MoneyUtils;
import com.jubensha.store.dm.service.DmScheduleService;
import com.jubensha.store.dm.vo.DmPerformanceVO;
import com.jubensha.store.member.entity.Member;
import com.jubensha.store.member.mapper.MemberMapper;
import com.jubensha.store.order.entity.Order;
import com.jubensha.store.order.enums.OrderStatus;
import com.jubensha.store.order.mapper.OrderMapper;
import com.jubensha.store.script.entity.Script;
import com.jubensha.store.script.mapper.ScriptMapper;
import com.jubensha.store.session.entity.PlaySession;
import com.jubensha.store.session.enums.SessionStatus;
import com.jubensha.store.session.mapper.PlaySessionMapper;
import com.jubensha.store.statistics.entity.DailyStat;
import com.jubensha.store.statistics.enums.StatMetric;
import com.jubensha.store.statistics.mapper.DailyStatMapper;
import com.jubensha.store.statistics.vo.CategoryPieVO;
import com.jubensha.store.statistics.vo.HotScriptVO;
import com.jubensha.store.statistics.vo.OccupancyVO;
import com.jubensha.store.statistics.vo.OverviewVO;
import com.jubensha.store.statistics.vo.RepeatVO;
import com.jubensha.store.statistics.vo.TrendVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 经营统计服务。
 *
 * <p><b>统计口径（与 README 保持一致）：</b></p>
 * <ul>
 *   <li>营业额 = 已支付订单实付金额合计 - 已退款金额（口径受 statistics.revenue.definition 控制）</li>
 *   <li>上座率 = 已售座位 / 总座位（已取消场次不计入分母）</li>
 *   <li>复购率 = 周期内消费≥2 次的会员数 / 周期内消费会员数</li>
 *   <li>热销剧本 = 周期内场次营收降序</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StatisticsServiceImpl implements StatisticsService {

    private final DailyStatMapper dailyStatMapper;
    private final OrderMapper orderMapper;
    private final PlaySessionMapper playSessionMapper;
    private final MemberMapper memberMapper;
    private final ScriptMapper scriptMapper;
    private final DmScheduleService dmScheduleService;

    // ==================== 概览 ====================

    public OverviewVO overview() {
        LocalDate today = LocalDate.now();
        OverviewVO vo = new OverviewVO();
        vo.setStatDate(today);

        LocalDateTime dayStart = today.atStartOfDay();
        LocalDateTime dayEnd = today.atTime(LocalTime.MAX);
        BigDecimal todayRevenue = sumRevenue(dayStart, dayEnd);
        vo.setTodayRevenue(todayRevenue);
        vo.setYesterdayRevenue(sumRevenue(today.minusDays(1).atStartOfDay(), today.minusDays(1).atTime(LocalTime.MAX)));
        vo.setRevenueGrowth(growth(vo.getTodayRevenue(), vo.getYesterdayRevenue()));

        vo.setTodaySessions((int) sessionCount(today, today));
        vo.setTodayOrders((int) orderCount(dayStart, dayEnd, true));
        vo.setTodayOccupancy(occupancyOf(today, today));
        vo.setTodayNewMembers((int) (memberMapper.selectCount(Wrappers.<Member>lambdaQuery()
                .ge(Member::getJoinAt, dayStart)) == null ? 0
                : memberMapper.selectCount(Wrappers.<Member>lambdaQuery().ge(Member::getJoinAt, dayStart))));

        vo.setWeekRevenue(sumRevenue(today.minusDays(6).atStartOfDay(), dayEnd));
        vo.setMonthRevenue(sumRevenue(today.minusDays(29).atStartOfDay(), dayEnd));
        vo.setMonthOrders((int) orderCount(today.minusDays(29).atStartOfDay(), dayEnd, true));
        vo.setTotalMembers(memberMapper.selectCount(null));
        vo.setTotalScripts(scriptMapper.selectCount(null));
        vo.setMonthRepeatRate(repeat(today.minusDays(29), today).getRepeatRate());
        return vo;
    }

    // ==================== 趋势 ====================

    public List<TrendVO> trend(String metric, LocalDate start, LocalDate end) {
        LocalDate from = start == null ? LocalDate.now().minusDays(13) : start;
        LocalDate to = end == null ? LocalDate.now() : end;
        StatMetric statMetric = StatMetric.of(metric);
        List<DailyStat> stats = dailyStats(from, to);
        return stats.stream().map(stat -> {
            TrendVO vo = new TrendVO();
            vo.setDate(stat.getStatDate().toString());
            vo.setLabel(stat.getStatDate().toString().substring(5));
            vo.setValue(switch (statMetric) {
                case ORDER_COUNT -> BigDecimal.valueOf(stat.getOrderCount() == null ? 0 : stat.getOrderCount());
                case SESSION_COUNT -> BigDecimal.valueOf(stat.getSessionCount() == null ? 0 : stat.getSessionCount());
                case OCCUPANCY_RATE -> MoneyUtils.scale(stat.getOccupancyRate());
                case NEW_MEMBER -> BigDecimal.valueOf(stat.getNewMemberCount() == null ? 0 : stat.getNewMemberCount());
                case REPEAT_RATE -> MoneyUtils.scale(stat.getRepeatRate());
                default -> MoneyUtils.scale(stat.getRevenue());
            });
            vo.setSecondaryValue(MoneyUtils.scale(stat.getRevenue()));
            return vo;
        }).toList();
    }

    // ==================== 上座率 ====================

    public List<OccupancyVO> occupancy(LocalDate start, LocalDate end, String groupBy) {
        LocalDate from = start == null ? LocalDate.now().minusDays(13) : start;
        LocalDate to = end == null ? LocalDate.now() : end;
        if ("SLOT".equalsIgnoreCase(groupBy)) {
            List<PlaySession> sessions = sessionsBetween(from, to);
            Map<Long, List<PlaySession>> bySlot = sessions.stream()
                    .filter(s -> s.getTimeSlotId() != null)
                    .collect(Collectors.groupingBy(PlaySession::getTimeSlotId));
            List<OccupancyVO> result = new ArrayList<>();
            bySlot.forEach((slotId, list) -> result.add(buildOccupancy("时段 " + slotId, "SLOT", list)));
            result.sort(Comparator.comparing(OccupancyVO::getName));
            return result;
        }
        return dailyStats(from, to).stream().map(stat -> {
            OccupancyVO vo = new OccupancyVO();
            vo.setName(stat.getStatDate().toString());
            vo.setType("DATE");
            vo.setSeatTotal(stat.getSeatTotal());
            vo.setSeatSold(stat.getSeatSold());
            vo.setRate(MoneyUtils.scale(stat.getOccupancyRate()));
            vo.setSessionCount(stat.getSessionCount());
            return vo;
        }).toList();
    }

    // ==================== DM 排行 ====================

    public List<DmPerformanceVO> dmRanking(LocalDate start, LocalDate end, int limit) {
        LocalDate from = start == null ? LocalDate.now().minusDays(29) : start;
        LocalDate to = end == null ? LocalDate.now() : end;
        List<DmPerformanceVO> all = dmScheduleService.performance(from.atStartOfDay(), to.atTime(LocalTime.MAX));
        return all.stream().limit(Math.max(limit, 1)).toList();
    }

    // ==================== 热销剧本 ====================

    public List<HotScriptVO> hotScripts(LocalDate start, LocalDate end, int limit) {
        LocalDate from = start == null ? LocalDate.now().minusDays(29) : start;
        LocalDate to = end == null ? LocalDate.now() : end;
        QueryWrapper<PlaySession> wrapper = new QueryWrapper<>();
        wrapper.select("script_id",
                        "count(*) as session_count",
                        "sum(seat_sold) as player_count",
                        "sum(revenue_amount) as revenue",
                        "sum(seat_total) as seat_total")
                .ge("session_date", from)
                .le("session_date", to)
                .ne("status", SessionStatus.CANCELLED.getCode())
                .groupBy("script_id")
                .orderByDesc("revenue")
                .last("limit " + Math.max(limit, 1));
        List<Map<String, Object>> rows = playSessionMapper.selectMaps(wrapper);
        if (rows.isEmpty()) {
            return List.of();
        }
        List<Long> scriptIds = rows.stream().map(row -> toLong(row.get("script_id")))
                .filter(Objects::nonNull).toList();
        Map<Long, Script> scripts = scriptMapper.selectBatchIds(scriptIds).stream()
                .collect(Collectors.toMap(Script::getId, Function.identity(), (a, b) -> a));
        return rows.stream().map(row -> {
            Long scriptId = toLong(row.get("script_id"));
            Script script = scripts.get(scriptId);
            HotScriptVO vo = new HotScriptVO();
            vo.setScriptId(scriptId);
            vo.setSalesCount(toInt(row.get("session_count")));
            vo.setPlayerCount(toInt(row.get("player_count")));
            vo.setRevenue(MoneyUtils.scale(toDecimal(row.get("revenue"))));
            int seatTotal = toInt(row.get("seat_total"));
            vo.setOccupancyRate(seatTotal == 0 ? BigDecimal.ZERO
                    : BigDecimal.valueOf(vo.getPlayerCount() * 100.0 / seatTotal).setScale(2, RoundingMode.HALF_UP));
            if (script != null) {
                vo.setName(script.getName());
                vo.setCover(script.getCover());
                vo.setRating(script.getRating());
                vo.setCategory(script.getCategory() == null ? null : script.getCategory().getCode());
                vo.setCategoryLabel(script.getCategory() == null ? null : script.getCategory().getLabel());
            }
            return vo;
        }).toList();
    }

    // ==================== 题材占比 ====================

    public List<CategoryPieVO> categoryPie(LocalDate start, LocalDate end) {
        LocalDate from = start == null ? LocalDate.now().minusDays(29) : start;
        LocalDate to = end == null ? LocalDate.now() : end;
        List<PlaySession> sessions = sessionsBetween(from, to);
        if (sessions.isEmpty()) {
            return List.of();
        }
        Map<Long, Script> scripts = scriptMapper.selectBatchIds(sessions.stream()
                        .map(PlaySession::getScriptId).distinct().toList()).stream()
                .collect(Collectors.toMap(Script::getId, Function.identity(), (a, b) -> a));
        Map<String, BigDecimal> revenueByCategory = new java.util.LinkedHashMap<>();
        for (PlaySession session : sessions) {
            Script script = scripts.get(session.getScriptId());
            if (script == null || script.getCategory() == null) {
                continue;
            }
            revenueByCategory.merge(script.getCategory().getCode(),
                    MoneyUtils.nullToZero(session.getRevenueAmount()), BigDecimal::add);
        }
        BigDecimal total = revenueByCategory.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        List<CategoryPieVO> result = new ArrayList<>();
        revenueByCategory.forEach((code, value) -> {
            CategoryPieVO vo = new CategoryPieVO();
            vo.setCode(code);
            com.jubensha.store.script.enums.ScriptCategory category =
                    com.jubensha.store.script.enums.ScriptCategory.of(code);
            vo.setName(category == null ? code : category.getLabel());
            vo.setValue(MoneyUtils.scale(value));
            vo.setPercent(total.signum() == 0 ? BigDecimal.ZERO
                    : value.multiply(new BigDecimal("100")).divide(total, 2, RoundingMode.HALF_UP));
            result.add(vo);
        });
        result.sort(Comparator.comparing(CategoryPieVO::getValue).reversed());
        return result;
    }

    // ==================== 复购率 ====================

    public RepeatVO repeat(LocalDate start, LocalDate end) {
        LocalDate from = start == null ? LocalDate.now().minusDays(29) : start;
        LocalDate to = end == null ? LocalDate.now() : end;
        LocalDateTime fromTime = from.atStartOfDay();
        LocalDateTime toTime = to.atTime(LocalTime.MAX);

        List<Order> orders = orderMapper.selectList(Wrappers.<Order>lambdaQuery()
                .ge(Order::getPayTime, fromTime)
                .le(Order::getPayTime, toTime)
                .in(Order::getStatus, OrderStatus.PAID, OrderStatus.COMPLETED, OrderStatus.REFUNDED));
        Set<Long> consumeUserIds = orders.stream().map(Order::getUserId)
                .filter(Objects::nonNull).collect(Collectors.toSet());

        RepeatVO vo = new RepeatVO();
        vo.setPeriod(from + " ~ " + to);
        vo.setConsumeMembers(consumeUserIds.size());
        vo.setNewMembers((int) (memberMapper.selectCount(Wrappers.<Member>lambdaQuery()
                .ge(Member::getJoinAt, fromTime)) == null ? 0
                : memberMapper.selectCount(Wrappers.<Member>lambdaQuery().ge(Member::getJoinAt, fromTime))));
        BigDecimal revenue = orders.stream().map(o -> MoneyUtils.nullToZero(o.getPaidAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        vo.setAvgOrderAmount(orders.isEmpty() ? BigDecimal.ZERO
                : revenue.divide(BigDecimal.valueOf(orders.size()), 2, RoundingMode.HALF_UP));
        vo.setAvgConsumePerMember(consumeUserIds.isEmpty() ? BigDecimal.ZERO
                : revenue.divide(BigDecimal.valueOf(consumeUserIds.size()), 2, RoundingMode.HALF_UP));

        if (consumeUserIds.isEmpty()) {
            vo.setRepeatMembers(0);
            vo.setRepeatRate(BigDecimal.ZERO);
            return vo;
        }
        // 复购口径：统计周期内消费次数 >= 2 的会员，而不是全生命周期累计场次
        Map<Long, Long> consumeCounts = orders.stream()
                .filter(o -> o.getUserId() != null)
                .collect(Collectors.groupingBy(Order::getUserId, Collectors.counting()));
        long repeat = consumeCounts.values().stream().filter(c -> c >= 2).count();
        vo.setRepeatMembers((int) repeat);
        vo.setRepeatRate(BigDecimal.valueOf(repeat * 100.0 / consumeUserIds.size())
                .setScale(2, RoundingMode.HALF_UP));
        return vo;
    }

    // ==================== 快照重建 ====================

    /** 重建某日统计快照（定时任务每日 01:10 调用，也可由管理端手动触发） */
    @Transactional(rollbackFor = Exception.class)
    public DailyStat rebuild(LocalDate date) {
        DailyStat stat = buildStat(date);
        DailyStat exists = dailyStatMapper.selectOne(Wrappers.<DailyStat>lambdaQuery()
                .eq(DailyStat::getStatDate, date).last("limit 1"));
        if (exists == null) {
            dailyStatMapper.insert(stat);
        } else {
            stat.setId(exists.getId());
            dailyStatMapper.updateById(stat);
        }
        log.info("统计快照重建完成 date={} 营业额={}", date, stat.getRevenue());
        return stat;
    }

    /** 若快照缺失则现场计算（保证报表首次访问也有数据） */
    public List<DailyStat> dailyStats(LocalDate from, LocalDate to) {
        List<DailyStat> stats = dailyStatMapper.selectList(Wrappers.<DailyStat>lambdaQuery()
                .ge(DailyStat::getStatDate, from)
                .le(DailyStat::getStatDate, to)
                .orderByAsc(DailyStat::getStatDate));
        Map<LocalDate, DailyStat> map = stats.stream()
                .collect(Collectors.toMap(DailyStat::getStatDate, Function.identity(), (a, b) -> a));
        List<DailyStat> result = new ArrayList<>();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            DailyStat stat = map.get(date);
            result.add(stat != null ? stat : buildStat(date));
        }
        return result;
    }

    private DailyStat buildStat(LocalDate date) {
        LocalDateTime from = date.atStartOfDay();
        LocalDateTime to = date.atTime(LocalTime.MAX);
        DailyStat stat = new DailyStat();
        stat.setStatDate(date);

        List<PlaySession> sessions = sessionsBetween(date, date);
        int seatTotal = sessions.stream().mapToInt(s -> s.getSeatTotal() == null ? 0 : s.getSeatTotal()).sum();
        int seatSold = sessions.stream().mapToInt(s -> s.getSeatSold() == null ? 0 : s.getSeatSold()).sum();
        stat.setSessionCount(sessions.size());
        stat.setFinishedCount((int) sessions.stream()
                .filter(s -> s.getStatus() == SessionStatus.FINISHED).count());
        stat.setSeatTotal(seatTotal);
        stat.setSeatSold(seatSold);
        stat.setOccupancyRate(seatTotal == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(seatSold * 100.0 / seatTotal).setScale(2, RoundingMode.HALF_UP));

        List<Order> orders = orderMapper.selectList(Wrappers.<Order>lambdaQuery()
                .ge(Order::getCreatedAt, from).le(Order::getCreatedAt, to));
        stat.setOrderCount(orders.size());
        stat.setPaidOrderCount((int) orders.stream().filter(o -> o.getStatus() != null && o.getStatus().paid()).count());
        stat.setRevenue(sumRevenue(from, to));
        stat.setRefundAmount(orders.stream().map(o -> MoneyUtils.nullToZero(o.getRefundAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP));

        stat.setNewMemberCount((int) (memberMapper.selectCount(Wrappers.<Member>lambdaQuery()
                .ge(Member::getJoinAt, from).le(Member::getJoinAt, to)) == null ? 0
                : memberMapper.selectCount(Wrappers.<Member>lambdaQuery()
                .ge(Member::getJoinAt, from).le(Member::getJoinAt, to))));

        RepeatVO repeat = repeat(date, date);
        stat.setConsumeMembers(repeat.getConsumeMembers());
        stat.setRepeatMembers(repeat.getRepeatMembers());
        stat.setRepeatRate(repeat.getRepeatRate());
        return stat;
    }

    // ==================== 工具 ====================

    private List<PlaySession> sessionsBetween(LocalDate from, LocalDate to) {
        return playSessionMapper.selectList(Wrappers.<PlaySession>lambdaQuery()
                .ge(PlaySession::getSessionDate, from)
                .le(PlaySession::getSessionDate, to)
                .ne(PlaySession::getStatus, SessionStatus.CANCELLED));
    }

    private long sessionCount(LocalDate from, LocalDate to) {
        Long count = playSessionMapper.selectCount(Wrappers.<PlaySession>lambdaQuery()
                .ge(PlaySession::getSessionDate, from)
                .le(PlaySession::getSessionDate, to)
                .ne(PlaySession::getStatus, SessionStatus.CANCELLED));
        return count == null ? 0 : count;
    }

    private long orderCount(LocalDateTime from, LocalDateTime to, boolean paidOnly) {
        Long count = orderMapper.selectCount(Wrappers.<Order>lambdaQuery()
                .ge(Order::getCreatedAt, from).le(Order::getCreatedAt, to)
                .in(paidOnly, Order::getStatus, OrderStatus.PAID, OrderStatus.COMPLETED));
        return count == null ? 0 : count;
    }

    /** 营业额 = 实付 - 退款（只统计已支付及之后的状态） */
    private BigDecimal sumRevenue(LocalDateTime from, LocalDateTime to) {
        List<Order> orders = orderMapper.selectList(Wrappers.<Order>lambdaQuery()
                .ge(Order::getPayTime, from).le(Order::getPayTime, to)
                .in(Order::getStatus, OrderStatus.PAID, OrderStatus.COMPLETED, OrderStatus.REFUNDED));
        BigDecimal paid = orders.stream().map(o -> MoneyUtils.nullToZero(o.getPaidAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal refunded = orders.stream().map(o -> MoneyUtils.nullToZero(o.getRefundAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return MoneyUtils.subtract(paid, refunded);
    }

    private BigDecimal occupancyOf(LocalDate from, LocalDate to) {
        List<PlaySession> sessions = sessionsBetween(from, to);
        int seatTotal = sessions.stream().mapToInt(s -> s.getSeatTotal() == null ? 0 : s.getSeatTotal()).sum();
        int seatSold = sessions.stream().mapToInt(s -> s.getSeatSold() == null ? 0 : s.getSeatSold()).sum();
        return seatTotal == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(seatSold * 100.0 / seatTotal).setScale(2, RoundingMode.HALF_UP);
    }

    private OccupancyVO buildOccupancy(String name, String type, List<PlaySession> sessions) {
        OccupancyVO vo = new OccupancyVO();
        vo.setName(name);
        vo.setType(type);
        int seatTotal = sessions.stream().mapToInt(s -> s.getSeatTotal() == null ? 0 : s.getSeatTotal()).sum();
        int seatSold = sessions.stream().mapToInt(s -> s.getSeatSold() == null ? 0 : s.getSeatSold()).sum();
        vo.setSeatTotal(seatTotal);
        vo.setSeatSold(seatSold);
        vo.setSessionCount(sessions.size());
        vo.setRate(seatTotal == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(seatSold * 100.0 / seatTotal).setScale(2, RoundingMode.HALF_UP));
        return vo;
    }

    private BigDecimal growth(BigDecimal current, BigDecimal previous) {
        if (previous == null || previous.signum() == 0) {
            return current != null && current.signum() > 0 ? new BigDecimal("100.00") : BigDecimal.ZERO;
        }
        return current.subtract(previous).multiply(new BigDecimal("100"))
                .divide(previous, 2, RoundingMode.HALF_UP);
    }

    private Long toLong(Object value) {
        return value == null ? null : Long.valueOf(String.valueOf(value));
    }

    private Integer toInt(Object value) {
        return value == null ? 0 : new BigDecimal(String.valueOf(value)).intValue();
    }

    private BigDecimal toDecimal(Object value) {
        return value == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(value));
    }
}
