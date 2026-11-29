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
 * 角色与权限接口。
 */
@Tag(name = "角色权限", description = "角色 CRUD 与权限树")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class RoleController {

    private final com.jubensha.store.user.service.RoleService roleService;

    @Operation(summary = "角色列表")
    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('system:role') or hasAuthority('system:user')")
    public Result<List<com.jubensha.store.user.vo.RoleVO>> list() {
        return Result.success(roleService.list());
    }

    @Operation(summary = "新增/编辑角色")
    @PostMapping("/roles")
    @PreAuthorize("hasAuthority('system:role')")
    @OperLog(module = "系统设置", operation = "保存角色")
    public Result<Long> save(@Valid @RequestBody com.jubensha.store.user.dto.RoleSaveDTO dto) {
        return Result.success(roleService.save(dto));
    }

    @Operation(summary = "删除角色", description = "角色下存在用户时返回 10007")
    @DeleteMapping("/roles/{id}")
    @PreAuthorize("hasAuthority('system:role')")
    @OperLog(module = "系统设置", operation = "删除角色")
    public Result<Void> delete(@PathVariable Long id) {
        roleService.delete(id);
        return Result.success();
    }

    @Operation(summary = "权限树")
    @GetMapping("/permissions/tree")
    @PreAuthorize("hasAuthority('system:role') or hasAuthority('system:user')")
    public Result<List<com.jubensha.store.user.vo.PermissionVO>> tree() {
        return Result.success(roleService.permissionTree());
    }
}
