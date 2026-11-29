package com.jubensha.store.member.controller;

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
 * 会员等级与储值规则接口。
 */
@Tag(name = "会员等级", description = "会员等级折扣体系与储值赠额规则配置")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class MemberConfigController {

    private final com.jubensha.store.member.service.MemberConfigService memberConfigService;

    @Operation(summary = "会员等级列表", description = "公开接口，玩家端展示权益")
    @GetMapping("/member-levels")
    public Result<List<com.jubensha.store.member.vo.MemberLevelVO>> levels() {
        return Result.success(memberConfigService.levels());
    }

    @Operation(summary = "保存会员等级", description = "权限 member:level")
    @PostMapping("/member-levels")
    @PreAuthorize("hasAuthority('member:level')")
    @OperLog(module = "会员管理", operation = "保存会员等级")
    public Result<Long> saveLevel(@Valid @RequestBody com.jubensha.store.member.dto.MemberLevelSaveDTO dto) {
        return Result.success(memberConfigService.saveLevel(dto));
    }

    @Operation(summary = "编辑会员等级", description = "权限 member:level；路径 id 优先于请求体 id")
    @PutMapping("/member-levels/{id}")
    @PreAuthorize("hasAuthority('member:level')")
    @OperLog(module = "会员管理", operation = "编辑会员等级")
    public Result<Long> updateLevel(@PathVariable Long id,
                                    @Valid @RequestBody com.jubensha.store.member.dto.MemberLevelSaveDTO dto) {
        dto.setId(id);
        return Result.success(memberConfigService.saveLevel(dto));
    }

    @Operation(summary = "储值规则列表", description = "公开接口")
    @GetMapping("/recharge-rules")
    public Result<List<com.jubensha.store.member.vo.RechargeRuleVO>> rules() {
        return Result.success(memberConfigService.rechargeRules());
    }

    @Operation(summary = "保存储值规则", description = "权限 member:level")
    @PostMapping("/recharge-rules")
    @PreAuthorize("hasAuthority('member:level')")
    @OperLog(module = "会员管理", operation = "保存储值规则")
    public Result<Long> saveRule(@Valid @RequestBody com.jubensha.store.member.dto.RechargeRuleSaveDTO dto) {
        return Result.success(memberConfigService.saveRechargeRule(dto));
    }

    @Operation(summary = "编辑储值规则", description = "权限 member:level；路径 id 优先于请求体 id")
    @PutMapping("/recharge-rules/{id}")
    @PreAuthorize("hasAuthority('member:level')")
    @OperLog(module = "会员管理", operation = "编辑储值规则")
    public Result<Long> updateRule(@PathVariable Long id,
                                   @Valid @RequestBody com.jubensha.store.member.dto.RechargeRuleSaveDTO dto) {
        dto.setId(id);
        return Result.success(memberConfigService.saveRechargeRule(dto));
    }
}
