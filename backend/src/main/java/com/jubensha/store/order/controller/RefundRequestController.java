package com.jubensha.store.order.controller;

import com.jubensha.store.common.annotation.CurrentUser;
import com.jubensha.store.common.annotation.OperLog;
import com.jubensha.store.common.result.PageQuery;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.common.result.Result;
import com.jubensha.store.common.security.LoginUser;
import com.jubensha.store.order.dto.RefundApplyDTO;
import com.jubensha.store.order.dto.RefundReviewDTO;
import com.jubensha.store.order.service.RefundRequestService;
import com.jubensha.store.order.vo.RefundRequestVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 退款申请与审核。
 * <p>玩家申请 -> 门店审核 -> 通过后由 OrderService.refund 执行真正退款。</p>
 */
@Tag(name = "退款申请", description = "用户申请退款、门店审核退款申请")
@RestController
@RequestMapping("/api/v1/refund-requests")
@RequiredArgsConstructor
public class RefundRequestController {

    private final RefundRequestService service;

    @Operation(summary = "退款试算", description = "申请前展示精确的可退金额、违约金、实退金额，与审核口径一致")
    @GetMapping("/orders/{orderId}/estimate")
    public Result<com.jubensha.store.order.vo.RefundEstimateVO> estimate(@PathVariable Long orderId,
                                                                        @CurrentUser LoginUser loginUser) {
        return Result.success(service.estimateFor(orderId, loginUser.getUserId()));
    }

    @Operation(summary = "申请退款", description = "玩家自助申请，生成待审申请单；订单名额在审核通过前不释放")
    @PostMapping("/orders/{orderId}")
    @PreAuthorize("hasAuthority('order:refund:apply')")
    public Result<RefundRequestVO> apply(@PathVariable Long orderId,
                                         @Valid @RequestBody RefundApplyDTO dto,
                                         @CurrentUser LoginUser loginUser) {
        return Result.success("退款申请已提交，请等待门店审核", service.apply(orderId, loginUser.getUserId(), dto));
    }

    @Operation(summary = "撤回申请", description = "玩家撤回自己的待审退款申请")
    @PostMapping("/{id}/cancel")
    public Result<String> cancel(@PathVariable Long id, @CurrentUser LoginUser loginUser) {
        service.cancel(id, loginUser.getUserId());
        return Result.success("已撤回申请");
    }

    @Operation(summary = "我的订单待审申请", description = "返回该订单当前审核中的申请，无则 data=null")
    @GetMapping("/orders/{orderId}/pending")
    public Result<RefundRequestVO> myPending(@PathVariable Long orderId, @CurrentUser LoginUser loginUser) {
        return Result.success(service.myPending(orderId, loginUser.getUserId()));
    }

    @Operation(summary = "审核退款申请", description = "门店/客服同意或拒绝；同意时立即执行退款")
    @PostMapping("/{id}/review")
    @PreAuthorize("hasAuthority('order:refund')")
    @OperLog(module = "订单管理", operation = "审核退款申请")
    public Result<RefundRequestVO> review(@PathVariable Long id,
                                          @Valid @RequestBody RefundReviewDTO dto,
                                          @CurrentUser LoginUser loginUser) {
        return Result.success("审核完成", service.review(id, dto, loginUser.getUserId()));
    }

    @Operation(summary = "退款申请分页", description = "管理端审核列表；status 可选 PENDING/APPROVED/REJECTED/CANCELLED")
    @GetMapping
    @PreAuthorize("hasAuthority('order:refund')")
    public Result<PageResult<RefundRequestVO>> page(@Valid PageQuery query,
                                                     @RequestParam(required = false) String status) {
        return Result.success(service.page(query, status));
    }
}
