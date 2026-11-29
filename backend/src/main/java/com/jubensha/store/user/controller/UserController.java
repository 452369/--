package com.jubensha.store.user.controller;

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
 * 用户管理接口（管理端）。
 */
@Tag(name = "用户管理", description = "用户列表、编辑、启停、角色分配")
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final com.jubensha.store.user.service.UserService userService;
    private final com.jubensha.store.user.service.RoleService roleService;

    @Operation(summary = "用户分页", description = "支持关键字/状态/角色筛选")
    @GetMapping
    @PreAuthorize("hasAuthority('system:user')")
    public Result<PageResult<com.jubensha.store.user.vo.UserVO>> page(
            @Valid com.jubensha.store.user.dto.UserQueryDTO query) {
        return Result.success(userService.page(query));
    }

    @Operation(summary = "用户详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('system:user')")
    public Result<com.jubensha.store.user.vo.UserVO> get(@PathVariable Long id) {
        return Result.success(userService.get(id));
    }

    @Operation(summary = "编辑用户", description = "管理员可同时调整角色")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('system:user')")
    @OperLog(module = "用户管理", operation = "编辑用户")
    public Result<Void> update(@PathVariable Long id,
                               @CurrentUser LoginUser loginUser,
                               @Valid @RequestBody com.jubensha.store.user.dto.UserSaveDTO dto) {
        userService.update(id, dto, loginUser.isAdmin());
        return Result.success();
    }

    @Operation(summary = "启用/禁用用户")
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('system:user')")
    @OperLog(module = "用户管理", operation = "启用或禁用用户")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        userService.updateStatus(id, status);
        return Result.success();
    }

    @Operation(summary = "分配角色")
    @PutMapping("/{id}/roles")
    @PreAuthorize("hasAuthority('system:user')")
    @OperLog(module = "用户管理", operation = "分配角色")
    public Result<Void> assignRoles(@PathVariable Long id, @RequestBody List<Long> roleIds) {
        userService.assignRoles(id, roleIds);
        return Result.success();
    }

    @Operation(summary = "重置密码")
    @PutMapping("/{id}/password")
    @PreAuthorize("hasAuthority('system:user')")
    @OperLog(module = "用户管理", operation = "重置密码", saveParams = false)
    public Result<Void> resetPassword(@PathVariable Long id, @RequestParam String password) {
        userService.resetPassword(id, password);
        return Result.success();
    }

    @Operation(summary = "用户已分配的角色 ID")
    @GetMapping("/{id}/roles")
    @PreAuthorize("hasAuthority('system:user')")
    public Result<java.util.Set<Long>> roles(@PathVariable Long id) {
        return Result.success(roleService.userRoleIds(id));
    }
}
