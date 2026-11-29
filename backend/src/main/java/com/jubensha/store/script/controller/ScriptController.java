package com.jubensha.store.script.controller;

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
 * 剧本库接口。
 */
@Tag(name = "剧本库", description = "剧本维护、筛选搜索、上下架、损坏维修")
@RestController
@RequestMapping("/api/v1/scripts")
@RequiredArgsConstructor
public class ScriptController {

    private final com.jubensha.store.script.service.ScriptService scriptService;

    @Operation(summary = "剧本分页", description = "支持题材/难度/人数/价格区间/关键字/状态筛选，公开接口")
    @GetMapping
    public Result<PageResult<com.jubensha.store.script.vo.ScriptVO>> page(
            @Valid com.jubensha.store.script.dto.ScriptQueryDTO query) {
        return Result.success(scriptService.page(query));
    }

    @Operation(summary = "首页推荐剧本", description = "带 30 秒 Redis 缓存")
    @GetMapping("/recommend")
    public Result<List<com.jubensha.store.script.vo.ScriptVO>> recommend(
            @RequestParam(defaultValue = "6") Integer limit) {
        return Result.success(scriptService.recommend(limit));
    }

    @Operation(summary = "剧本详情")
    @GetMapping("/{id}")
    public Result<com.jubensha.store.script.vo.ScriptDetailVO> detail(@PathVariable Long id) {
        return Result.success(scriptService.detail(id));
    }

    @Operation(summary = "剧本字典", description = "题材/难度/状态枚举，公开接口")
    @GetMapping("/dict")
    public Result<java.util.Map<String, Object>> dict() {
        return Result.success(scriptService.dict());
    }

    @Operation(summary = "新增剧本", description = "权限 script:create")
    @PostMapping
    @PreAuthorize("hasAuthority('script:create')")
    @OperLog(module = "剧本库", operation = "新增剧本")
    public Result<Long> create(@Valid @RequestBody com.jubensha.store.script.dto.ScriptSaveDTO dto) {
        return Result.success(scriptService.create(dto));
    }

    @Operation(summary = "编辑剧本", description = "权限 script:update")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('script:update')")
    @OperLog(module = "剧本库", operation = "编辑剧本")
    public Result<Void> update(@PathVariable Long id,
                               @Valid @RequestBody com.jubensha.store.script.dto.ScriptSaveDTO dto) {
        scriptService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除剧本", description = "软删除，权限 script:delete")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('script:delete')")
    @OperLog(module = "剧本库", operation = "删除剧本")
    public Result<Void> delete(@PathVariable Long id) {
        scriptService.delete(id);
        return Result.success();
    }

    @Operation(summary = "上架/下架/转维修", description = "权限 script:publish，自动写入状态记录")
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('script:publish')")
    @OperLog(module = "剧本库", operation = "变更剧本状态")
    public Result<Void> changeStatus(@PathVariable Long id,
                                     @CurrentUser LoginUser loginUser,
                                     @Valid @RequestBody com.jubensha.store.script.dto.ScriptStatusDTO dto) {
        scriptService.changeStatus(id, dto, loginUser.getUserId());
        return Result.success();
    }

    @Operation(summary = "剧本状态/维修记录")
    @GetMapping("/{id}/records")
    public Result<List<com.jubensha.store.script.vo.ScriptRecordVO>> records(@PathVariable Long id) {
        return Result.success(scriptService.records(id));
    }

    @Operation(summary = "登记损坏/维修", description = "权限 script:damage；损坏会扣减库存，报废自动转维修中")
    @PostMapping("/{id}/records")
    @PreAuthorize("hasAuthority('script:damage')")
    @OperLog(module = "剧本库", operation = "登记损坏或维修")
    public Result<Long> addRecord(@PathVariable Long id,
                                  @CurrentUser LoginUser loginUser,
                                  @Valid @RequestBody com.jubensha.store.script.dto.ScriptRecordDTO dto) {
        return Result.success(scriptService.addRecord(id, dto, loginUser.getUserId()));
    }
}
