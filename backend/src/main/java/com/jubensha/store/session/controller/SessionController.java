package com.jubensha.store.session.controller;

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
 * 场次接口。
 */
@Tag(name = "场次管理", description = "场次列表、开台、安排 DM、核销、结场、取消")
@RestController
@RequestMapping("/api/v1/sessions")
@RequiredArgsConstructor
public class SessionController {

    private final com.jubensha.store.session.service.SessionService sessionService;

    @Operation(summary = "场次分页", description = "支持日期区间/状态/DM/剧本/房间筛选")
    @GetMapping
    @PreAuthorize("hasAuthority('session:view')")
    public Result<PageResult<com.jubensha.store.session.vo.SessionVO>> page(
            @Valid com.jubensha.store.session.dto.SessionQueryDTO query) {
        return Result.success(sessionService.page(query));
    }

    @Operation(summary = "场次详情", description = "含关联订单与玩家名单")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('session:view')")
    public Result<com.jubensha.store.session.vo.SessionDetailVO> detail(@PathVariable Long id) {
        return Result.success(sessionService.detail(id));
    }

    @Operation(summary = "散客开台", description = "建场次并生成散客订单，权限 session:create")
    @PostMapping
    @PreAuthorize("hasAuthority('session:create')")
    @OperLog(module = "场次管理", operation = "散客开台")
    public Result<Long> create(@Valid @RequestBody com.jubensha.store.session.dto.SessionCreateDTO dto,
                               @CurrentUser LoginUser loginUser) {
        return Result.success("开台成功", sessionService.createWalkIn(dto, loginUser.getUserId()));
    }

    @Operation(summary = "安排 DM", description = "权限 session:assign；冲突时返回 50002 并给出冲突时段")
    @PutMapping("/{id}/dm")
    @PreAuthorize("hasAuthority('session:assign')")
    @OperLog(module = "场次管理", operation = "安排DM")
    public Result<com.jubensha.store.session.vo.SessionVO> assignDm(
            @PathVariable Long id,
            @Valid @RequestBody com.jubensha.store.session.dto.AssignDmDTO dto,
            @CurrentUser LoginUser loginUser) {
        return Result.success("安排成功", sessionService.assignDm(id, dto, loginUser.getUserId()));
    }

    @Operation(summary = "可用 DM 推荐", description = "无冲突 + 题材匹配 + 评分/负载综合排序")
    @GetMapping("/{id}/available-dms")
    @PreAuthorize("hasAuthority('session:assign')")
    public Result<List<com.jubensha.store.session.vo.DmCandidateVO>> availableDms(@PathVariable Long id) {
        return Result.success(sessionService.availableDms(id));
    }

    @Operation(summary = "核销/开场", description = "权限 session:checkin")
    @PostMapping("/{id}/checkin")
    @PreAuthorize("hasAuthority('session:checkin')")
    @OperLog(module = "场次管理", operation = "核销开场")
    public Result<Void> checkin(@PathVariable Long id) {
        sessionService.checkin(id);
        return Result.success();
    }

    @Operation(summary = "结场", description = "完成订单、回写剧本销量与 DM 绩效")
    @PostMapping("/{id}/finish")
    @PreAuthorize("hasAuthority('session:checkin')")
    @OperLog(module = "场次管理", operation = "结场")
    public Result<Void> finish(@PathVariable Long id) {
        sessionService.finish(id);
        return Result.success();
    }

    @Operation(summary = "取消场次", description = "释放排班并对已支付订单发起退款")
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('session:create')")
    @OperLog(module = "场次管理", operation = "取消场次")
    public Result<Void> cancel(@PathVariable Long id, @RequestParam(required = false) String reason) {
        sessionService.cancel(id, reason == null ? "门店原因取消" : reason);
        return Result.success();
    }

    @Operation(summary = "房间列表")
    @GetMapping("/rooms")
    @PreAuthorize("hasAuthority('session:view')")
    public Result<List<com.jubensha.store.session.vo.RoomVO>> rooms() {
        return Result.success(sessionService.enabledRooms().stream().map(room -> {
            com.jubensha.store.session.vo.RoomVO vo = new com.jubensha.store.session.vo.RoomVO();
            org.springframework.beans.BeanUtils.copyProperties(room, vo);
            vo.setStatus(room.getStatus());
            return vo;
        }).toList());
    }

    @Operation(summary = "营业时段列表", description = "公开接口")
    @GetMapping("/time-slots")
    public Result<List<com.jubensha.store.session.vo.TimeSlotVO>> timeSlots() {
        return Result.success(sessionService.enabledSlots().stream().map(slot -> {
            com.jubensha.store.session.vo.TimeSlotVO vo = new com.jubensha.store.session.vo.TimeSlotVO();
            vo.setId(slot.getId());
            vo.setCode(slot.getCode());
            vo.setName(slot.getName());
            vo.setStartTime(slot.getStartTime() == null ? null : slot.getStartTime().toString());
            vo.setEndTime(slot.getEndTime() == null ? null : slot.getEndTime().toString());
            vo.setCrossDay(slot.getCrossDay());
            vo.setSort(slot.getSort());
            return vo;
        }).toList());
    }

    @Operation(summary = "本周排班矩阵数据", description = "行=DM、列=时段，供排班日历使用")
    @GetMapping("/schedule-matrix")
    @PreAuthorize("hasAuthority('session:view')")
    public Result<List<com.jubensha.store.session.vo.SessionVO>> matrix(@RequestParam String start) {
        com.jubensha.store.session.dto.SessionQueryDTO query =
                new com.jubensha.store.session.dto.SessionQueryDTO();
        query.setStartDate(LocalDate.parse(start));
        query.setEndDate(LocalDate.parse(start).plusDays(6));
        query.setSize(100);
        return Result.success(sessionService.page(query).getRecords());
    }
}
