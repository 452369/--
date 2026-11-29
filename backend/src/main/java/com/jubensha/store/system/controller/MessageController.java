package com.jubensha.store.system.controller;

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
 * 站内消息接口。
 */
@Tag(name = "站内消息", description = "我的消息、未读数、标记已读")
@RestController
@RequestMapping("/api/v1/system/messages")
@RequiredArgsConstructor
public class MessageController {

    private final com.jubensha.store.system.service.MessageService messageService;

    @Operation(summary = "我的消息")
    @GetMapping
    public Result<PageResult<com.jubensha.store.system.vo.MessageVO>> myMessages(
            @Valid com.jubensha.store.common.result.PageQuery query,
            @CurrentUser LoginUser loginUser) {
        return Result.success(messageService.myMessages(loginUser.getUserId(), query));
    }

    @Operation(summary = "未读消息数")
    @GetMapping("/unread-count")
    public Result<Long> unreadCount(@CurrentUser LoginUser loginUser) {
        return Result.success(messageService.unreadCount(loginUser.getUserId()));
    }

    @Operation(summary = "标记单条已读")
    @PutMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable Long id, @CurrentUser LoginUser loginUser) {
        messageService.markRead(loginUser.getUserId(), id);
        return Result.success();
    }

    @Operation(summary = "全部标记已读")
    @PutMapping("/read-all")
    public Result<Void> markAllRead(@CurrentUser LoginUser loginUser) {
        messageService.markAllRead(loginUser.getUserId());
        return Result.success();
    }
}
