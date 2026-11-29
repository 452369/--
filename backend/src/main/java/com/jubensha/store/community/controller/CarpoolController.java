package com.jubensha.store.community.controller;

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

/**
 * 拼车广场接口。
 */
@Tag(name = "拼车广场", description = "发帖、回复、状态管理")
@RestController
@RequestMapping("/api/v1/carpools")
@RequiredArgsConstructor
public class CarpoolController {

    private final com.jubensha.store.community.service.CarpoolService carpoolService;

    @Operation(summary = "拼车帖分页", description = "公开接口")
    @GetMapping
    public Result<PageResult<com.jubensha.store.community.vo.CarpoolPostVO>> page(
            @Valid com.jubensha.store.community.dto.CarpoolQueryDTO query,
            @CurrentUser(required = false) LoginUser loginUser) {
        return Result.success(carpoolService.page(query, loginUser == null ? null : loginUser.getUserId()));
    }

    @Operation(summary = "拼车帖详情", description = "公开接口，自动累计浏览量")
    @GetMapping("/{id}")
    public Result<com.jubensha.store.community.vo.CarpoolPostVO> detail(
            @PathVariable Long id,
            @CurrentUser(required = false) LoginUser loginUser) {
        return Result.success(carpoolService.detail(id, loginUser == null ? null : loginUser.getUserId()));
    }

    @Operation(summary = "发布拼车帖")
    @PostMapping
    @Idempotent(prefix = "carpool-create")
    public Result<Long> create(@Valid @RequestBody com.jubensha.store.community.dto.CarpoolSaveDTO dto,
                               @CurrentUser LoginUser loginUser) {
        return Result.success("发布成功", carpoolService.create(dto, loginUser.getUserId()));
    }

    @Operation(summary = "变更帖子状态", description = "招募中/已满员/已关闭/已取消，仅本人或管理员")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id,
                                     @Valid @RequestBody com.jubensha.store.community.dto.CarpoolStatusDTO dto,
                                     @CurrentUser LoginUser loginUser) {
        carpoolService.updateStatus(id, dto.getStatus(), loginUser.getUserId(),
                loginUser.isAdmin() || loginUser.hasRole("MANAGER"));
        return Result.success();
    }

    @Operation(summary = "回复拼车帖")
    @PostMapping("/{id}/reply")
    public Result<Long> reply(@PathVariable Long id,
                              @Valid @RequestBody com.jubensha.store.community.dto.CarpoolReplyDTO dto,
                              @CurrentUser LoginUser loginUser) {
        return Result.success("回复成功", carpoolService.reply(id, dto, loginUser.getUserId()));
    }

    @Operation(summary = "回复列表", description = "公开接口")
    @GetMapping("/{id}/replies")
    public Result<List<com.jubensha.store.community.vo.CarpoolReplyVO>> replies(@PathVariable Long id) {
        return Result.success(carpoolService.replies(id));
    }

    @Operation(summary = "删除拼车帖", description = "权限 community:delete")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('community:delete')")
    @OperLog(module = "社区管理", operation = "删除拼车帖")
    public Result<Void> delete(@PathVariable Long id) {
        carpoolService.delete(id);
        return Result.success();
    }
}
