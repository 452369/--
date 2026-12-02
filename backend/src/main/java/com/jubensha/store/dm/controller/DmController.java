package com.jubensha.store.dm.controller;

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
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

/**
 * DM 档案、排班与绩效接口。
 */
@Tag(name = "DM排班", description = "DM 档案、排班冲突检测、绩效排行")
@RestController
@RequestMapping("/api/v1/dms")
@RequiredArgsConstructor
@Validated
public class DmController {

    private final com.jubensha.store.dm.service.DmService dmService;
    private final com.jubensha.store.dm.service.DmScheduleService dmScheduleService;

    @Operation(summary = "DM 分页", description = "支持等级/在岗状态/擅长题材/关键字筛选；公开接口")
    @GetMapping
    public Result<PageResult<com.jubensha.store.dm.vo.DmVO>> page(
            @Valid com.jubensha.store.dm.dto.DmQueryDTO query) {
        return Result.success(dmService.page(query));
    }

    @Operation(summary = "DM 详情", description = "includeSchedule=true 时附带未来 14 天排班")
    @GetMapping("/{id}")
    public Result<com.jubensha.store.dm.vo.DmDetailVO> detail(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean includeSchedule) {
        return Result.success(dmService.detail(id, includeSchedule));
    }

    @Operation(summary = "新增 DM", description = "同时创建登录账号并授予 DM 角色，权限 dm:create")
    @PostMapping
    @PreAuthorize("hasAuthority('dm:create')")
    @OperLog(module = "DM管理", operation = "新增DM")
    public Result<Long> create(@Valid @RequestBody com.jubensha.store.dm.dto.DmSaveDTO dto) {
        return Result.success(dmService.create(dto));
    }

    @Operation(summary = "编辑 DM", description = "权限 dm:update")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('dm:update')")
    @OperLog(module = "DM管理", operation = "编辑DM")
    public Result<Void> update(@PathVariable Long id,
                               @Valid @RequestBody com.jubensha.store.dm.dto.DmSaveDTO dto) {
        dmService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "排班分页")
    @GetMapping("/schedules")
    @PreAuthorize("hasAuthority('dm:view')")
    public Result<PageResult<com.jubensha.store.dm.vo.ScheduleVO>> schedules(
            @Valid com.jubensha.store.dm.dto.ScheduleQueryDTO query) {
        return Result.success(dmScheduleService.page(query));
    }

    @Operation(summary = "排班区间查询", description = "周排班视图使用，公开接口")
    @GetMapping("/schedules/range")
    public Result<List<com.jubensha.store.dm.vo.ScheduleVO>> scheduleRange(
            @RequestParam(required = false) Long dmId,
            @RequestParam String start,
            @RequestParam(required = false) String end) {
        return Result.success(dmScheduleService.range(dmId, LocalDate.parse(start),
                end == null ? LocalDate.parse(start).plusDays(6) : LocalDate.parse(end)));
    }

    @Operation(summary = "新增排班", description = "权限 dm:schedule；冲突返回 50002，message 含冲突时段")
    @PostMapping("/schedules")
    @PreAuthorize("hasAuthority('dm:schedule')")
    @OperLog(module = "DM管理", operation = "新增排班")
    public Result<com.jubensha.store.dm.vo.ScheduleVO> createSchedule(
            @Valid @RequestBody com.jubensha.store.dm.dto.ScheduleCreateDTO dto,
            @CurrentUser LoginUser loginUser) {
        return Result.success("排班成功", dmScheduleService.create(dto, loginUser.getUserId()));
    }

    @Operation(summary = "删除排班", description = "已关联场次的排班不可删除（50005）")
    @DeleteMapping("/schedules/{id}")
    @PreAuthorize("hasAuthority('dm:schedule')")
    @OperLog(module = "DM管理", operation = "删除排班")
    public Result<Void> deleteSchedule(@PathVariable Long id) {
        dmScheduleService.delete(id);
        return Result.success();
    }

    @Operation(summary = "我的排班", description = "DM 端查看自己的档期")
    @GetMapping("/me/schedules")
    public Result<List<com.jubensha.store.dm.vo.ScheduleVO>> mySchedules(
            @CurrentUser LoginUser loginUser,
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end) {
        var profile = dmService.findByUserId(loginUser.getUserId());
        if (profile == null) {
            return Result.success(List.of());
        }
        LocalDate from = start == null ? LocalDate.now() : LocalDate.parse(start);
        LocalDate to = end == null ? from.plusDays(13) : LocalDate.parse(end);
        return Result.success(dmScheduleService.range(profile.getId(), from, to));
    }

    @Operation(summary = "DM 绩效排行", description = "权限 dm:performance；period=WEEK/MONTH/QUARTER/ALL")
    @GetMapping("/performance/ranking")
    @PreAuthorize("hasAuthority('dm:performance') or hasAuthority('statistics:view')")
    public Result<List<com.jubensha.store.dm.vo.DmPerformanceVO>> ranking(
            @RequestParam(defaultValue = "MONTH") String period,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer limit) {
        LocalDate today = LocalDate.now();
        LocalDate from = switch (period == null ? "MONTH" : period.toUpperCase()) {
            case "WEEK" -> today.minusDays(6);
            case "QUARTER" -> today.minusDays(89);
            case "ALL" -> null;
            default -> today.minusDays(29);
        };
        return Result.success(dmScheduleService.performance(
                from == null ? null : from.atStartOfDay(),
                today.atTime(java.time.LocalTime.MAX)).stream().limit(limit).toList());
    }
}
