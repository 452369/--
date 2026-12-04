package com.jubensha.store.order.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jubensha.store.common.config.AppProperties;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.common.result.PageQuery;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.common.lock.DistributedLock;
import com.jubensha.store.common.security.SecurityUtils;
import com.jubensha.store.common.util.MoneyUtils;
import com.jubensha.store.order.dto.RefundApplyDTO;
import com.jubensha.store.order.dto.RefundDTO;
import com.jubensha.store.order.dto.RefundReviewDTO;
import com.jubensha.store.order.entity.Order;
import com.jubensha.store.order.entity.RefundRequest;
import com.jubensha.store.order.enums.OrderEvent;
import com.jubensha.store.order.enums.OrderStatus;
import com.jubensha.store.order.mapper.OrderMapper;
import com.jubensha.store.order.statemachine.OrderStateMachine;
import com.jubensha.store.order.mapper.RefundRequestMapper;
import com.jubensha.store.order.vo.RefundEstimateVO;
import com.jubensha.store.order.vo.RefundRequestVO;
import com.jubensha.store.group.service.GroupRefundSeatService;
import com.jubensha.store.script.entity.Script;
import com.jubensha.store.script.mapper.ScriptMapper;
import com.jubensha.store.system.service.SystemConfigService;
import com.jubensha.store.user.entity.SysUser;
import com.jubensha.store.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 退款申请单服务：用户申请 -> 门店审核 -> 通过后复用 OrderService.refund() 执行退款。
 *
 * <p>订单主状态在申请期间保持 PAID、名额不释放，避免「申请了却没退、座位被他人占用」。</p>
 */
@Service
@RequiredArgsConstructor
public class RefundRequestService {

    private final RefundRequestMapper requestMapper;
    private final OrderMapper orderMapper;
    private final OrderService orderService;
    private final SystemConfigService configService;
    private final SysUserMapper sysUserMapper;
    private final ScriptMapper scriptMapper;
    private final OrderStateMachine orderStateMachine;
    private final DistributedLock distributedLock;
    private final GroupRefundSeatService groupRefundSeatService;

    /** 退款试算：用户在申请弹窗里看到的精确退款金额，与实际审核时口径一致 */
    public RefundEstimateVO estimateFor(Long orderId, Long userId) {
        Order order = orderService.require(orderId);
        if (!Objects.equals(order.getUserId(), userId)) {
            throw new BizException(ErrorCode.ORDER_NOT_BELONG_TO_USER);
        }
        RefundEstimateVO vo = new RefundEstimateVO();
        BigDecimal paid = MoneyUtils.nullToZero(order.getPaidAmount());
        BigDecimal refunded = MoneyUtils.nullToZero(order.getRefundAmount());
        BigDecimal refundable = MoneyUtils.subtract(paid, refunded);
        int freeHours = configService.getInt("order.cancel.free.hours", 24);
        BigDecimal feeRate = configService.getDecimal("order.cancel.fee.rate", new BigDecimal("0.30"));
        LocalDateTime sessionStart = order.getSessionStartTime();
        Long hoursToSession = null;
        boolean chargeFee = false;
        if (sessionStart != null) {
            long minutes = java.time.Duration.between(LocalDateTime.now(), sessionStart).toMinutes();
            hoursToSession = Math.max(0, minutes / 60);
            chargeFee = minutes < freeHours * 60L;
        }
        BigDecimal fee = chargeFee ? MoneyUtils.min(MoneyUtils.multiply(refundable, feeRate), refundable) : BigDecimal.ZERO;
        vo.setRefundable(refundable);
        vo.setFee(fee);
        vo.setActualRefund(MoneyUtils.subtract(refundable, fee));
        vo.setFeeRate(feeRate);
        vo.setFreeHours(freeHours);
        vo.setHoursToSession(hoursToSession);
        vo.setChargeFee(chargeFee);
        return vo;
    }

    /** 用户提交退款申请；返回刚创建的申请单 */
    @Transactional(rollbackFor = Exception.class)
    public RefundRequestVO apply(Long orderId, Long userId, RefundApplyDTO dto) {
        // 按 orderId 加锁：防止并发重复申请产生两条 PENDING（查后插无原子性）
        return distributedLock.executeWithLock("jbs:lock:refund-apply:" + orderId, 5, 15,
                () -> doApply(orderId, userId, dto));
    }

    private RefundRequestVO doApply(Long orderId, Long userId, RefundApplyDTO dto) {
        Order order = orderService.require(orderId);
        if (!Objects.equals(order.getUserId(), userId)) {
            throw new BizException(ErrorCode.ORDER_NOT_BELONG_TO_USER);
        }
        // 撤回/拒绝后订单会回到 PAID，可再次申请；REFUNDING 说明已有待审申请
        if (order.getStatus() != OrderStatus.PAID && order.getStatus() != OrderStatus.REFUNDING) {
            throw new BizException(ErrorCode.ORDER_STATUS_ILLEGAL, "仅已支付订单可申请退款");
        }
        LocalDateTime sessionStart = order.getSessionStartTime();
        if (sessionStart != null && !LocalDateTime.now().isBefore(sessionStart)) {
            throw new BizException(ErrorCode.ORDER_STATUS_ILLEGAL, "场次已开场，请联系门店处理退款");
        }
        // 一单同时只允许一条待审申请
        RefundRequest pending = findPending(orderId);
        if (pending != null) {
            throw new BizException(ErrorCode.ORDER_STATUS_ILLEGAL, "该订单已有退款申请正在审核中");
        }

        RefundRequest request = new RefundRequest();
        request.setOrderId(orderId);
        request.setUserId(userId);
        request.setOrderNo(order.getOrderNo());
        request.setScriptId(order.getScriptId());
        request.setReason(dto.getReason());
        // 预估金额快照（与门店审核时执行退款的口径一致）
        BigDecimal[] estimate = estimate(order);
        request.setAmount(estimate[0]);
        request.setFee(estimate[1]);
        request.setStatus(RefundStatus.PENDING.name());
        requestMapper.insert(request);
        // 订单进入「退款中」，售后列表可见；同时视为退出拼局，立即释放名额给别人
        order.setStatus(orderStateMachine.fire(order.getStatus(), OrderEvent.REFUND_APPLY));
        orderMapper.updateById(order);
        groupRefundSeatService.releaseOnApply(orderId);
        return toVo(request);
    }

    /** 用户撤回自己的待审申请 */
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long requestId, Long userId) {
        RefundRequest request = requestMapper.selectById(requestId);
        if (request == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND, "退款申请不存在");
        }
        if (!Objects.equals(request.getUserId(), userId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权撤回他人的退款申请");
        }
        if (!RefundStatus.PENDING.name().equals(request.getStatus())) {
            throw new BizException(ErrorCode.ORDER_STATUS_ILLEGAL, "该申请已处理，无法撤回");
        }
        request.setStatus(RefundStatus.CANCELLED.name());
        requestMapper.updateById(request);
        // 订单从「退款中」回到「已支付」，恢复拼局名额
        Order order = orderMapper.selectById(request.getOrderId());
        if (order != null && order.getStatus() == OrderStatus.REFUNDING) {
            order.setStatus(orderStateMachine.fire(order.getStatus(), OrderEvent.REFUND_REJECT));
            orderMapper.updateById(order);
            groupRefundSeatService.restoreOnReject(order.getId());
        }
    }

    /** 门店审核：同意则执行真正退款，拒绝仅改状态 */
    @Transactional(rollbackFor = Exception.class)
    public RefundRequestVO review(Long requestId, RefundReviewDTO dto, Long operatorId) {
        RefundRequest request = requestMapper.selectById(requestId);
        if (request == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND, "退款申请不存在");
        }
        if (!RefundStatus.PENDING.name().equals(request.getStatus())) {
            throw new BizException(ErrorCode.ORDER_STATUS_ILLEGAL, "该申请已处理，请勿重复审核");
        }
        boolean approved = Boolean.TRUE.equals(dto.getApproved());
        Order order = orderMapper.selectById(request.getOrderId());
        if (approved) {
            // 复用原退款逻辑（门店身份、按规则扣违约金），退款失败会整体回滚。
            // 订单此时为 REFUNDING，paid() 含 REFUNDING，refund() 内部 fire(REFUND) → REFUNDED。
            RefundDTO refundDto = new RefundDTO();
            refundDto.setReason(request.getReason());
            orderService.refund(request.getOrderId(), refundDto, operatorId, true, true);
            // 名额已在申请时释放，这里把成员转终态 REFUNDED
            groupRefundSeatService.finalizeOnRefund(order.getGroupId(), order.getUserId());
            request.setStatus(RefundStatus.APPROVED.name());
        } else {
            request.setStatus(RefundStatus.REJECTED.name());
            // 拒绝：订单从「退款中」回到「已支付」，恢复拼局名额
            if (order != null && order.getStatus() == OrderStatus.REFUNDING) {
                order.setStatus(orderStateMachine.fire(order.getStatus(), OrderEvent.REFUND_REJECT));
                orderMapper.updateById(order);
                groupRefundSeatService.restoreOnReject(order.getId());
            }
        }
        request.setReviewBy(operatorId);
        request.setReviewAt(LocalDateTime.now());
        request.setReviewNote(dto.getNote());
        requestMapper.updateById(request);
        return toVo(request);
    }

    /** 当前订单的待审申请（玩家端判断按钮状态） */
    public RefundRequestVO myPending(Long orderId, Long userId) {
        if (orderId == null) return null;
        RefundRequest r = requestMapper.selectOne(Wrappers.<RefundRequest>lambdaQuery()
                .eq(RefundRequest::getOrderId, orderId)
                .eq(RefundRequest::getStatus, RefundStatus.PENDING.name())
                .eq(RefundRequest::getDeleted, 0)
                .orderByDesc(RefundRequest::getId)
                .last("limit 1"));
        if (r == null || !Objects.equals(r.getUserId(), userId)) return null;
        return toVo(r);
    }

    /** 订单当前退款申请状态码（给订单 VO 展示用），无申请返回 null */
    public String statusOfOrder(Long orderId) {
        if (orderId == null) return null;
        RefundRequest r = requestMapper.selectOne(Wrappers.<RefundRequest>lambdaQuery()
                .eq(RefundRequest::getOrderId, orderId)
                .eq(RefundRequest::getStatus, RefundStatus.PENDING.name())
                .eq(RefundRequest::getDeleted, 0)
                .orderByDesc(RefundRequest::getId)
                .last("limit 1"));
        return r == null ? null : r.getStatus();
    }

    /** 管理端分页查询退款申请（可按状态筛选） */
    public PageResult<RefundRequestVO> page(PageQuery query, String status) {
        Page<RefundRequest> page = query.toPage(RefundRequest.class, "id");
        var wrapper = Wrappers.<RefundRequest>lambdaQuery()
                .eq(status != null && !status.isBlank(), RefundRequest::getStatus, status)
                .orderByAsc(RefundRequest::getStatus)
                .orderByDesc(RefundRequest::getId);
        Page<RefundRequest> result = requestMapper.selectPage(page, wrapper);
        return PageResult.of(result, this::toVo);
    }

    private RefundRequest findPending(Long orderId) {
        return requestMapper.selectOne(Wrappers.<RefundRequest>lambdaQuery()
                .eq(RefundRequest::getOrderId, orderId)
                .eq(RefundRequest::getStatus, RefundStatus.PENDING.name())
                .eq(RefundRequest::getDeleted, 0)
                .last("limit 1"));
    }

    /** 预估退款：[0]=实退金额, [1]=违约金；口径与 OrderServiceImpl.refund 一致 */
    private BigDecimal[] estimate(Order order) {
        BigDecimal paid = MoneyUtils.nullToZero(order.getPaidAmount());
        BigDecimal refunded = MoneyUtils.nullToZero(order.getRefundAmount());
        BigDecimal refundable = MoneyUtils.subtract(paid, refunded);
        int freeHours = configService.getInt("order.cancel.free.hours", 24);
        BigDecimal feeRate = configService.getDecimal("order.cancel.fee.rate", new BigDecimal("0.30"));
        BigDecimal fee = BigDecimal.ZERO;
        LocalDateTime sessionStart = order.getSessionStartTime();
        if (sessionStart != null && LocalDateTime.now().isAfter(sessionStart.minusHours(freeHours))) {
            fee = MoneyUtils.min(MoneyUtils.multiply(refundable, feeRate), refundable);
        }
        return new BigDecimal[]{MoneyUtils.subtract(refundable, fee), fee};
    }

    private RefundRequestVO toVo(RefundRequest r) {
        RefundRequestVO vo = new RefundRequestVO();
        vo.setId(r.getId());
        vo.setOrderId(r.getOrderId());
        vo.setOrderNo(r.getOrderNo());
        vo.setUserId(r.getUserId());
        vo.setScriptId(r.getScriptId());
        vo.setReason(r.getReason());
        vo.setAmount(r.getAmount());
        vo.setFee(r.getFee());
        vo.setStatus(r.getStatus());
        vo.setStatusLabel(statusLabel(r.getStatus()));
        vo.setReviewNote(r.getReviewNote());
        vo.setReviewAt(r.getReviewAt());
        vo.setCreatedAt(r.getCreatedAt());
        // 预计完成时间：配置化时限，前端展示「预计 X 小时内处理」
        int hours = configService.getInt("refund.review.hours", 48);
        vo.setReviewHours(hours);
        if (r.getCreatedAt() != null) {
            vo.setExpectedAt(r.getCreatedAt().plusHours(hours));
        }
        if (r.getScriptId() != null) {
            Script script = scriptMapper.selectById(r.getScriptId());
            vo.setScriptName(script == null ? null : script.getName());
        }
        SysUser user = sysUserMapper.selectById(r.getUserId());
        vo.setUserNickname(user == null ? null : user.getNickname());
        return vo;
    }

    private static String statusLabel(String status) {
        if (status == null) return "";
        return switch (status) {
            case "PENDING" -> "审核中";
            case "APPROVED" -> "已通过";
            case "REJECTED" -> "已拒绝";
            case "CANCELLED" -> "已撤回";
            default -> status;
        };
    }

    /** 退款申请状态枚举（内部使用） */
    private enum RefundStatus { PENDING, APPROVED, REJECTED, CANCELLED }
}
