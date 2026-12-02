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

import java.util.Map;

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

    @Operation(summary = "发起支付", description = """
            幂等：@Idempotent + 分布式锁 + 订单状态机三层防护。
            余额支付(BALANCE)同步扣款并直接结算；第三方渠道返回 payParams，订单保持待支付，
            由 POST /orders/pay/callback 异步回调推进为已支付。余额不足返回 60002。
            """)
    @PostMapping("/{id}/pay")
    @Idempotent(prefix = "order-pay")
    public Result<com.jubensha.store.order.vo.PayResultVO> pay(@PathVariable Long id,
                                                               @Valid @RequestBody com.jubensha.store.order.dto.PayDTO dto,
                                                               @CurrentUser LoginUser loginUser) {
        com.jubensha.store.order.vo.PayResultVO result = orderService.pay(id, dto, loginUser.getUserId());
        boolean pending = com.jubensha.store.order.enums.PaymentStatus.PENDING.getCode()
                .equals(result.getPayStatus());
        return Result.success(pending ? "请完成支付" : "支付成功", result);
    }

    @Operation(summary = "支付渠道", description = "返回当前激活的支付网关（mock/wechat），前端据此渲染支付方式")
    @GetMapping("/pay/channel")
    public Result<Map<String, String>> payChannel() {
        return Result.success(Map.of("channel", orderService.activePayChannel()));
    }

    @Operation(summary = "模拟支付确认", description = """
            仅 app.pay.channel=mock 可用：内部用 MockPaymentGateway 生成合法签名，
            再复用支付回调逻辑，本地演示流程与真实网关完全一致。
            """)
    @PostMapping("/pay/mock-confirm")
    public Result<Void> mockConfirm(@RequestParam("paymentNo") String paymentNo,
                                    @CurrentUser LoginUser loginUser) {
        orderService.mockConfirm(paymentNo, loginUser.getUserId());
        return Result.success();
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

    @Operation(summary = "订单退款", description = """
            门店/客服需 order:refund（可指定金额、部分退款）；
            用户自助需 order:refund:apply，只能退本人订单、只能全额、场次开场后不可自助退款。
            违约金按开场前 N 小时规则在服务端计算，客户端传入的金额对自助退款无效。
            """)
    @PostMapping("/{id}/refund")
    @PreAuthorize("hasAnyAuthority('order:refund','order:refund:apply')")
    @OperLog(module = "订单管理", operation = "订单退款")
    public Result<com.jubensha.store.order.vo.RefundVO> refund(@PathVariable Long id,
                                                               @Valid @RequestBody com.jubensha.store.order.dto.RefundDTO dto,
                                                               @CurrentUser LoginUser loginUser) {
        boolean staff = loginUser.isAdmin() || loginUser.hasPermission("order:refund");
        return Result.success("退款成功", orderService.refund(id, dto, loginUser.getUserId(), staff));
    }

    @Operation(summary = "入场二维码", description = "返回 SVG（内容 JBS:{核销码}）；仅订单本人或门店角色可取")
    @GetMapping("/{id}/qrcode")
    public Result<String> qrcode(@PathVariable Long id, @CurrentUser LoginUser loginUser) {
        boolean staff = loginUser.isAdmin() || loginUser.hasRole("MANAGER") || loginUser.hasRole("STAFF");
        return Result.success(orderService.checkinQrcode(id, loginUser.getUserId(), staff));
    }

    @Operation(summary = "核销入场", description = """
            门店扫玩家订单二维码（内容 JBS:XXXX）或手工输入 8 位核销码。
            校验：码存在 → 归属场次（传 sessionId 时）→ 订单已支付 → 未核销；重复核销直接拒绝。
            """)
    @PostMapping("/checkin")
    @PreAuthorize("hasAuthority('session:checkin')")
    @OperLog(module = "订单管理", operation = "核销入场")
    public Result<com.jubensha.store.order.vo.CheckinResultVO> checkin(
            @Valid @RequestBody com.jubensha.store.order.dto.OrderCheckinDTO dto,
            @CurrentUser LoginUser loginUser) {
        return Result.success("核销成功",
                orderService.checkin(dto.getCode(), dto.getSessionId(), loginUser.getUserId()));
    }

    @Operation(summary = "支付回调", description = """
            第三方网关异步回调；验签失败直接拒绝且不改状态，idempotent_key 唯一索引 + 流水
            PENDING→SUCCESS 条件更新保证重复推送只生效一次；匿名可达（安全基线由验签保证）。
            """)
    @PostMapping({"/pay/callback", "/payment/callback"})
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
