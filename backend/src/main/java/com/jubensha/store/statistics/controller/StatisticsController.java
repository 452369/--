package com.jubensha.store.statistics.controller;

import java.util.List;
import com.jubensha.store.common.result.Result;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.common.annotation.CurrentUser;
import com.jubensha.store.common.security.LoginUser;
import com.jubensha.store.common.annotation.Idempotent;
import com.jubensha.store.common.annotation.OperLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

/**
 * 经营统计接口。
 */
@Tag(name = "经营统计", description = "概览、趋势、上座率、DM 排行、热销剧本、复购率")
@RestController
@RequestMapping("/api/v1/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final com.jubensha.store.statistics.service.StatisticsService statisticsService;

    @Operation(summary = "经营概览", description = "今日/昨日/本周/本月核心指标与环比")
    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('statistics:view')")
    public Result<com.jubensha.store.statistics.vo.OverviewVO> overview() {
        return Result.success(statisticsService.overview());
    }

    @Operation(summary = "趋势数据", description = "metric=REVENUE/ORDER_COUNT/SESSION_COUNT/OCCUPANCY_RATE/NEW_MEMBER/REPEAT_RATE")
    @GetMapping("/trend")
    @PreAuthorize("hasAuthority('statistics:view')")
    public Result<List<com.jubensha.store.statistics.vo.TrendVO>> trend(
            @RequestParam(defaultValue = "REVENUE") String metric,
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end) {
        return Result.success(statisticsService.trend(metric, parse(start), parse(end)));
    }

    @Operation(summary = "上座率", description = "groupBy=DATE 按天，groupBy=SLOT 按时段")
    @GetMapping("/occupancy")
    @PreAuthorize("hasAuthority('statistics:view')")
    public Result<List<com.jubensha.store.statistics.vo.OccupancyVO>> occupancy(
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end,
            @RequestParam(defaultValue = "DATE") String groupBy) {
        return Result.success(statisticsService.occupancy(parse(start), parse(end), groupBy));
    }

    @Operation(summary = "DM 绩效排行")
    @GetMapping("/dm-ranking")
    @PreAuthorize("hasAuthority('statistics:view')")
    public Result<List<com.jubensha.store.dm.vo.DmPerformanceVO>> dmRanking(
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end,
            @RequestParam(defaultValue = "10") Integer limit) {
        return Result.success(statisticsService.dmRanking(parse(start), parse(end), limit));
    }

    @Operation(summary = "热销剧本分析", description = "用于辅助采购决策")
    @GetMapping("/hot-scripts")
    @PreAuthorize("hasAuthority('statistics:view')")
    public Result<List<com.jubensha.store.statistics.vo.HotScriptVO>> hotScripts(
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end,
            @RequestParam(defaultValue = "10") Integer limit) {
        return Result.success(statisticsService.hotScripts(parse(start), parse(end), limit));
    }

    @Operation(summary = "题材营收占比")
    @GetMapping("/category-pie")
    @PreAuthorize("hasAuthority('statistics:view')")
    public Result<List<com.jubensha.store.statistics.vo.CategoryPieVO>> categoryPie(
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end) {
        return Result.success(statisticsService.categoryPie(parse(start), parse(end)));
    }

    @Operation(summary = "复购率分析")
    @GetMapping("/repeat")
    @PreAuthorize("hasAuthority('statistics:view')")
    public Result<com.jubensha.store.statistics.vo.RepeatVO> repeat(
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end) {
        return Result.success(statisticsService.repeat(parse(start), parse(end)));
    }

    @Operation(summary = "重建某日统计快照", description = "权限 statistics:export")
    @PostMapping("/rebuild")
    @PreAuthorize("hasAuthority('statistics:export')")
    @OperLog(module = "经营统计", operation = "重建统计快照")
    public Result<com.jubensha.store.statistics.entity.DailyStat> rebuild(@RequestParam String date) {
        return Result.success(statisticsService.rebuild(LocalDate.parse(date)));
    }

    private LocalDate parse(String value) {
        return value == null || value.isBlank() ? null : LocalDate.parse(value);
    }
}
