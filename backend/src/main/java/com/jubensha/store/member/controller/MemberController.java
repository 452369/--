package com.jubensha.store.member.controller;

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
 * 会员接口。
 */
@Tag(name = "会员管理", description = "会员列表、储值、积分、流水")
@RestController
@RequestMapping("/api/v1/members")
@RequiredArgsConstructor
public class MemberController {

    private final com.jubensha.store.member.service.MemberService memberService;

    @Operation(summary = "会员分页", description = "权限 member:view")
    @GetMapping
    @PreAuthorize("hasAuthority('member:view')")
    public Result<PageResult<com.jubensha.store.member.vo.MemberVO>> page(
            @Valid com.jubensha.store.member.dto.MemberQueryDTO query) {
        return Result.success(memberService.page(query));
    }

    @Operation(summary = "我的会员信息")
    @GetMapping("/me")
    public Result<com.jubensha.store.member.vo.MemberVO> me(@CurrentUser LoginUser loginUser) {
        return Result.success(memberService.me(loginUser.getUserId()));
    }

    @Operation(summary = "我要储值", description = "玩家自助储值，仅限本人会员；按规则赠额并写流水；需幂等键 X-Idem-Key")
    @PostMapping("/me/recharge")
    @Idempotent(prefix = "member-recharge")
    public Result<com.jubensha.store.member.vo.BalanceFlowVO> rechargeSelf(
            @Valid @RequestBody com.jubensha.store.member.dto.RechargeDTO dto,
            @CurrentUser LoginUser loginUser) {
        return Result.success("储值成功", memberService.rechargeByUser(loginUser.getUserId(), dto));
    }

    @Operation(summary = "会员详情", description = "含最近流水与升级差额")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('member:view')")
    public Result<com.jubensha.store.member.vo.MemberDetailVO> detail(@PathVariable Long id) {
        return Result.success(memberService.get(id));
    }

    @Operation(summary = "储值", description = "按规则赠额并写流水；需幂等键 X-Idem-Key")
    @PostMapping("/{id}/recharge")
    @PreAuthorize("hasAuthority('member:recharge')")
    @Idempotent(prefix = "member-recharge")
    @OperLog(module = "会员管理", operation = "会员储值")
    public Result<com.jubensha.store.member.vo.BalanceFlowVO> recharge(@PathVariable Long id,
                                                                       @Valid @RequestBody com.jubensha.store.member.dto.RechargeDTO dto,
                                                                       @CurrentUser LoginUser loginUser) {
        return Result.success("储值成功", memberService.recharge(id, dto, loginUser.getUserId()));
    }

    @Operation(summary = "积分调整", description = "权限 member:points；必须填写调整原因")
    @PostMapping("/{id}/points/adjust")
    @PreAuthorize("hasAuthority('member:points')")
    @OperLog(module = "会员管理", operation = "积分调整")
    public Result<Void> adjustPoints(@PathVariable Long id,
                                     @Valid @RequestBody com.jubensha.store.member.dto.PointsAdjustDTO dto,
                                     @CurrentUser LoginUser loginUser) {
        memberService.adjustPoints(id, dto, loginUser.getUserId());
        return Result.success();
    }

    @Operation(summary = "储值流水", description = "管理端可查任意会员；玩家端仅限本人")
    @GetMapping("/{id}/balance-flows")
    public Result<PageResult<com.jubensha.store.member.vo.BalanceFlowVO>> balanceFlows(
            @PathVariable Long id, @Valid com.jubensha.store.common.result.PageQuery query) {
        memberService.assertReadable(id);
        return Result.success(memberService.balanceFlows(id, query));
    }

    @Operation(summary = "积分流水", description = "管理端可查任意会员；玩家端仅限本人")
    @GetMapping("/{id}/points-flows")
    public Result<PageResult<com.jubensha.store.member.vo.PointsFlowVO>> pointsFlows(
            @PathVariable Long id, @Valid com.jubensha.store.common.result.PageQuery query) {
        memberService.assertReadable(id);
        return Result.success(memberService.pointsFlows(id, query));
    }
}
