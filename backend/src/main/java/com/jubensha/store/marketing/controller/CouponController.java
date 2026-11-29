package com.jubensha.store.marketing.controller;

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
 * 优惠券接口。
 */
@Tag(name = "优惠券", description = "券模板、发放、领取、券包、核销")
@RestController
@RequestMapping("/api/v1/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final com.jubensha.store.marketing.service.CouponService couponService;
    private final com.jubensha.store.order.service.OrderService orderService;

    @Operation(summary = "券模板分页", description = "权限 coupon:view")
    @GetMapping
    @PreAuthorize("hasAuthority('coupon:view')")
    public Result<PageResult<com.jubensha.store.marketing.vo.CouponVO>> page(
            @Valid com.jubensha.store.marketing.dto.CouponQueryDTO query) {
        return Result.success(couponService.page(query));
    }

    @Operation(summary = "创建优惠券", description = "权限 coupon:create")
    @PostMapping
    @PreAuthorize("hasAuthority('coupon:create')")
    @OperLog(module = "营销中心", operation = "创建优惠券")
    public Result<Long> create(@Valid @RequestBody com.jubensha.store.marketing.dto.CouponSaveDTO dto) {
        return Result.success(couponService.create(dto));
    }

    @Operation(summary = "编辑优惠券", description = "权限 coupon:create")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('coupon:create')")
    @OperLog(module = "营销中心", operation = "编辑优惠券")
    public Result<Void> update(@PathVariable Long id,
                               @Valid @RequestBody com.jubensha.store.marketing.dto.CouponSaveDTO dto) {
        couponService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "停发/恢复发放")
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('coupon:create')")
    @OperLog(module = "营销中心", operation = "变更优惠券状态")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        couponService.updateStatus(id, status);
        return Result.success();
    }

    @Operation(summary = "批量发放", description = "权限 coupon:issue；分布式锁 + 乐观锁防超发")
    @PostMapping("/{id}/issue")
    @PreAuthorize("hasAuthority('coupon:issue')")
    @OperLog(module = "营销中心", operation = "发放优惠券")
    public Result<Integer> issue(@PathVariable Long id,
                                 @Valid @RequestBody com.jubensha.store.marketing.dto.CouponIssueDTO dto) {
        return Result.success("发放完成", couponService.issue(id, dto));
    }

    @Operation(summary = "当前用户可用券试算",
            description = "按剧本与人数试算每张券的优惠金额与可用性（含不可用原因），支付页「换一张券」使用")
    @GetMapping("/available")
    public Result<java.util.List<com.jubensha.store.marketing.vo.MemberCouponVO>> available(
            @RequestParam(required = false) Long scriptId,
            @RequestParam(required = false) Long orderId,
            @RequestParam(defaultValue = "1") Integer playerCount,
            @RequestParam(required = false) Long memberCouponId,
            @RequestParam(required = false) Integer pointsUsed,
            @CurrentUser LoginUser loginUser) {
        com.jubensha.store.order.dto.OrderPreviewDTO dto = new com.jubensha.store.order.dto.OrderPreviewDTO();
        dto.setPlayerCount(playerCount);
        dto.setMemberCouponId(memberCouponId);
        dto.setPointsUsed(pointsUsed);
        Long targetScriptId = scriptId;
        if (targetScriptId == null && orderId != null) {
            targetScriptId = orderService.require(orderId).getScriptId();
        }
        if (targetScriptId == null) {
            return Result.success(java.util.List.of());
        }
        dto.setScriptId(targetScriptId);
        return Result.success(orderService.preview(dto, loginUser.getUserId()).getAvailableCoupons());
    }

    @Operation(summary = "我的券包", description = "status=UNUSED/USED/EXPIRED")
    @GetMapping("/mine")
    public Result<PageResult<com.jubensha.store.marketing.vo.MemberCouponVO>> mine(
            @RequestParam(required = false) String status,
            @Valid com.jubensha.store.common.result.PageQuery query,
            @CurrentUser LoginUser loginUser) {
        return Result.success(couponService.mine(loginUser.getUserId(), status, query));
    }

    @Operation(summary = "领取优惠券", description = "限领校验；需幂等键 X-Idem-Key")
    @PostMapping("/{couponId}/receive")
    @Idempotent(prefix = "coupon-receive")
    public Result<com.jubensha.store.marketing.vo.MemberCouponVO> receive(@PathVariable Long couponId,
                                                                          @CurrentUser LoginUser loginUser) {
        return Result.success("领取成功", couponService.receive(loginUser.getUserId(), couponId));
    }

    @Operation(summary = "核销券码", description = "权限 coupon:verify；需幂等键 X-Idem-Key")
    @PostMapping("/verify")
    @PreAuthorize("hasAuthority('coupon:verify')")
    @Idempotent(prefix = "coupon-verify")
    @OperLog(module = "营销中心", operation = "核销优惠券")
    public Result<com.jubensha.store.marketing.vo.MemberCouponVO> verify(
            @Valid @RequestBody com.jubensha.store.marketing.dto.CouponVerifyDTO dto) {
        return Result.success("核销成功", couponService.verify(dto));
    }
}
