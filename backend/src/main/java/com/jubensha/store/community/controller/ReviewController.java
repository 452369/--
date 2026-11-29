package com.jubensha.store.community.controller;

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
 * 评价接口。
 */
@Tag(name = "剧本评价", description = "发布评价、点赞、评分分布")
@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final com.jubensha.store.community.service.ReviewService reviewService;

    @Operation(summary = "评价分页", description = "公开接口；剧透内容仅返回标记，由前端折叠")
    @GetMapping
    public Result<PageResult<com.jubensha.store.community.vo.ReviewVO>> page(
            @Valid com.jubensha.store.community.dto.ReviewQueryDTO query,
            @CurrentUser(required = false) LoginUser loginUser) {
        return Result.success(reviewService.page(query, loginUser == null ? null : loginUser.getUserId()));
    }

    @Operation(summary = "我的评价")
    @GetMapping("/mine")
    public Result<PageResult<com.jubensha.store.community.vo.ReviewVO>> mine(
            @Valid com.jubensha.store.community.dto.ReviewQueryDTO query,
            @CurrentUser LoginUser loginUser) {
        query.setMine(true);
        return Result.success(reviewService.page(query, loginUser.getUserId()));
    }

    @Operation(summary = "发布评价", description = "必须基于已完成订单，每单仅可评价一次；需幂等键")
    @PostMapping
    @Idempotent(prefix = "review-create")
    public Result<com.jubensha.store.community.vo.ReviewVO> create(
            @Valid @RequestBody com.jubensha.store.community.dto.ReviewCreateDTO dto,
            @CurrentUser LoginUser loginUser) {
        return Result.success("评价发布成功", reviewService.create(dto, loginUser.getUserId()));
    }

    @Operation(summary = "点赞/取消点赞")
    @PostMapping("/{id}/like")
    public Result<Boolean> like(@PathVariable Long id, @CurrentUser LoginUser loginUser) {
        return Result.success(reviewService.like(id, loginUser.getUserId()));
    }

    @Operation(summary = "剧本评分分布", description = "公开接口")
    @GetMapping("/script/{scriptId}/summary")
    public Result<com.jubensha.store.community.vo.ReviewSummaryVO> summary(@PathVariable Long scriptId) {
        return Result.success(reviewService.summary(scriptId));
    }

    @Operation(summary = "审核评价", description = "权限 community:audit")
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('community:audit')")
    @OperLog(module = "社区管理", operation = "审核评价")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam String status) {
        reviewService.updateStatus(id, status);
        return Result.success();
    }

    @Operation(summary = "删除评价", description = "权限 community:delete")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('community:delete')")
    @OperLog(module = "社区管理", operation = "删除评价")
    public Result<Void> delete(@PathVariable Long id) {
        reviewService.delete(id);
        return Result.success();
    }
}
