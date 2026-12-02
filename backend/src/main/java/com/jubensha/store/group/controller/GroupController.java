package com.jubensha.store.group.controller;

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
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

/**
 * 拼局接口。
 */
@Tag(name = "拼局预约", description = "发起拼局、报名、退出、锁局、解散、可用时段")
@RestController
@RequestMapping("/api/v1/groups")
@RequiredArgsConstructor
public class GroupController {

    private final com.jubensha.store.group.service.GroupService groupService;

    @Operation(summary = "发起拼局", description = "校验剧本上架、人数范围、时段可用；需幂等键 X-Idem-Key")
    @PostMapping
    @Idempotent(prefix = "group-create")
    @PreAuthorize("hasAuthority('group:create') or isAuthenticated()")
    public Result<com.jubensha.store.group.vo.GroupDetailVO> create(
            @CurrentUser LoginUser loginUser,
            @Valid @RequestBody com.jubensha.store.group.dto.GroupCreateDTO dto) {
        return Result.success("拼局创建成功", groupService.create(dto, loginUser.getUserId()));
    }

    @Operation(summary = "拼局分页", description = "公开接口；mine=true 时只返回我参与的拼局")
    @GetMapping
    public Result<PageResult<com.jubensha.store.group.vo.GroupVO>> page(
            @Valid com.jubensha.store.group.dto.GroupQueryDTO query,
            @CurrentUser(required = false) LoginUser loginUser) {
        return Result.success(groupService.page(query, loginUser == null ? null : loginUser.getUserId()));
    }

    @Operation(summary = "拼局详情", description = "含成员列表、我的订单、倒计时")
    @GetMapping("/{id}")
    public Result<com.jubensha.store.group.vo.GroupDetailVO> detail(
            @PathVariable Long id,
            @CurrentUser(required = false) LoginUser loginUser) {
        return Result.success(groupService.detail(id, loginUser == null ? null : loginUser.getUserId()));
    }

    @Operation(summary = "报名加入拼局", description = "Redis 分布式锁占座 + 乐观锁；满员自动成团；需幂等键")
    @PostMapping("/{id}/join")
    @Idempotent(prefix = "group-join")
    public Result<com.jubensha.store.group.vo.GroupDetailVO> join(@PathVariable Long id,
                                                                  @CurrentUser LoginUser loginUser) {
        return Result.success("报名成功", groupService.join(id, loginUser.getUserId()));
    }

    @Operation(summary = "退出拼局", description = "发起人不可退出；开场前 config 小时内禁止退出")
    @PostMapping("/{id}/quit")
    public Result<Void> quit(@PathVariable Long id, @CurrentUser LoginUser loginUser) {
        groupService.quit(id, loginUser.getUserId());
        return Result.success();
    }

    @Operation(summary = "取消/解散拼局", description = "发起人或店长操作，权限 group:cancel")
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('group:cancel') or isAuthenticated()")
    @OperLog(module = "拼局管理", operation = "取消拼局")
    public Result<Void> cancel(@PathVariable Long id,
                               @RequestParam(required = false) String reason,
                               @CurrentUser LoginUser loginUser) {
        groupService.cancel(id, reason, loginUser.getUserId(), loginUser.isAdmin() || loginUser.hasRole("MANAGER"));
        return Result.success();
    }

    @Operation(summary = "手动锁局", description = "权限 group:close；生成场次与全员订单")
    @PostMapping("/{id}/lock")
    @PreAuthorize("hasAuthority('group:close')")
    @OperLog(module = "拼局管理", operation = "手动锁局")
    public Result<com.jubensha.store.group.vo.GroupDetailVO> lock(@PathVariable Long id,
                                                                  @CurrentUser LoginUser loginUser) {
        return Result.success(groupService.lock(id, loginUser.getUserId()));
    }

    @Operation(summary = "转整车预约", description = "发起人包下剩余名额，权限 group:close")
    @PostMapping("/{id}/full-car")
    @PreAuthorize("hasAuthority('group:close')")
    @OperLog(module = "拼局管理", operation = "转整车预约")
    public Result<com.jubensha.store.group.vo.GroupDetailVO> convertFullCar(@PathVariable Long id,
                                                                            @CurrentUser LoginUser loginUser) {
        return Result.success(groupService.convertFullCar(id, loginUser.getUserId()));
    }

    @Operation(summary = "可用时段", description = "按剧本时长与已有拼局计算，公开接口")
    @GetMapping("/slots")
    public Result<List<com.jubensha.store.group.vo.SlotVO>> slots(
            @RequestParam Long scriptId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return Result.success(groupService.slots(scriptId, date));
    }
}
