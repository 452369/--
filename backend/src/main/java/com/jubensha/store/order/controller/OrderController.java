package com.jubensha.store.order.controller;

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
 * 订单与支付接口。
 */
@Tag(name = "订单支付", description = "结算试算、下单、支付、取消、退款、支付回调")
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final com.jubensha.store.order.service.OrderService orderService;

    @Operation(summary = "结算试算", description = "不落库；返回原价→等级折扣→券→积分→应付的完整明细与可用券列表")
    @PostMapping("/preview")
    public Result<com.jubensha.store.order.vo.SettlementVO> preview(
            @Valid @RequestBody com.jubensha.store.order.dto.OrderPreviewDTO dto,
            @CurrentUser LoginUser loginUser) {
        return Result.success(orderService.preview(dto, loginUser.getUserId()));
    }

    @Operation(summary = "创建订单", description = "支持拼局/整车/散客；需幂等键 X-Idem-Key")
    @PostMapping
    @Idempotent(prefix = "order-create")
    public Result<com.jubensha.store.order.vo.OrderDetailVO> create(
            @Valid @RequestBody com.jubensha.store.order.dto.OrderCreateDTO dto,
            @CurrentUser LoginUser loginUser) {
        return Result.success("下单成功", orderService.create(dto, loginUser.getUserId()));
    }

    @Operation(summary = "订单分页", description = "普通用户只看自己的订单；含 canPay/canCancel/canRefund 等操作标记")
    @GetMapping
    public Result<PageResult<com.jubensha.store.order.vo.OrderVO>> page(
            @Valid com.jubensha.store.order.dto.OrderQueryDTO query,
            @CurrentUser LoginUser loginUser) {
        boolean admin = loginUser.isAdmin() || loginUser.hasRole("MANAGER") || loginUser.hasRole("STAFF");
        return Result.success(orderService.page(query, loginUser.getUserId(), admin));
    }

    @Operation(summary = "订单详情", description = "含玩家名单、支付流水、退款流水")
    @GetMapping("/{id}")
    public Result<com.jubensha.store.order.vo.OrderDetailVO> detail(@PathVariable Long id,
                                                                    @CurrentUser LoginUser loginUser) {
        boolean admin = loginUser.isAdmin() || loginUser.hasRole("MANAGER") || loginUser.hasRole("STAFF");
        return Result.success(orderService.detail(id, loginUser.getUserId(), admin));
    }

    @Operation(summary = "支付订单", description = """
            幂等：@Idempotent + Redis 锁 + 订单状态机三层防护。
            支持 BALANCE(储值余额)/WECHAT/ALIPAY/CASH/MOCK；余额支付不足返回 60002。
            """)
    @PostMapping("/{id}/pay")
    @Idempotent(prefix = "order-pay")
    public Result<com.jubensha.store.order.vo.OrderDetailVO> pay(@PathVariable Long id,
                                                                 @Valid @RequestBody com.jubensha.store.order.dto.PayDTO dto,
                                                                 @CurrentUser LoginUser loginUser) {
        return Result.success("支付成功", orderService.pay(id, dto, loginUser.getUserId()));
    }

    @Operation(summary = "取消订单", description = "仅待支付状态可取消；自动回退优惠券")
    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id,
                               @RequestParam(required = false) String reason,
                               @CurrentUser LoginUser loginUser) {
        orderService.cancel(id, reason, loginUser.getUserId(),
                loginUser.isAdmin() || loginUser.hasRole("MANAGER"));
        return Result.success();
    }

    @Operation(summary = "订单退款", description = "权限 order:refund；按开场前 N 小时规则计算违约金")
    @PostMapping("/{id}/refund")
    @PreAuthorize("hasAuthority('order:refund')")
    @OperLog(module = "订单管理", operation = "订单退款")
    public Result<com.jubensha.store.order.vo.RefundVO> refund(@PathVariable Long id,
                                                               @Valid @RequestBody com.jubensha.store.order.dto.RefundDTO dto,
                                                               @CurrentUser LoginUser loginUser) {
        return Result.success("退款成功", orderService.refund(id, dto, loginUser.getUserId()));
    }

    @Operation(summary = "支付回调", description = "模拟第三方回调；idempotent_key 唯一索引保证重复推送只生效一次；无需鉴权")
    @PostMapping("/payment/callback")
    public Result<Void> callback(@Valid @RequestBody com.jubensha.store.order.dto.PaymentCallbackDTO dto) {
        orderService.handleCallback(dto);
        return Result.success();
    }

    @Operation(summary = "订单支付流水")
    @GetMapping("/{id}/payments")
    public Result<PageResult<com.jubensha.store.order.vo.PaymentVO>> payments(
            @PathVariable Long id,
            @Valid com.jubensha.store.common.result.PageQuery query,
            @CurrentUser LoginUser loginUser) {
        orderService.detail(id, loginUser.getUserId(),
                loginUser.isAdmin() || loginUser.hasRole("MANAGER") || loginUser.hasRole("STAFF"));
        return Result.success(orderService.payments(id, query));
    }
}
