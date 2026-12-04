package com.jubensha.store.order.service.impl;

import com.jubensha.store.order.service.OrderService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.common.lock.DistributedLock;
import com.jubensha.store.common.result.PageQuery;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.common.util.IdGenerator;
import com.jubensha.store.common.util.MoneyUtils;
import com.jubensha.store.community.entity.Review;
import com.jubensha.store.community.mapper.ReviewMapper;
import com.jubensha.store.group.entity.GroupMember;
import com.jubensha.store.group.entity.ScriptGroup;
import com.jubensha.store.group.enums.GroupMemberRole;
import com.jubensha.store.group.enums.GroupMemberStatus;
import com.jubensha.store.group.mapper.GroupMemberMapper;
import com.jubensha.store.group.mapper.ScriptGroupMapper;
import com.jubensha.store.marketing.service.CouponService;
import com.jubensha.store.member.entity.Member;
import com.jubensha.store.member.entity.MemberLevel;
import com.jubensha.store.member.enums.BalanceFlowType;
import com.jubensha.store.member.enums.PointsFlowType;
import com.jubensha.store.member.mapper.MemberLevelMapper;
import com.jubensha.store.member.service.MemberService;
import com.jubensha.store.order.dto.OrderCreateDTO;
import com.jubensha.store.order.dto.OrderPlayerDTO;
import com.jubensha.store.order.dto.OrderPreviewDTO;
import com.jubensha.store.order.dto.OrderQueryDTO;
import com.jubensha.store.order.dto.PayDTO;
import com.jubensha.store.order.dto.PaymentCallbackDTO;
import com.jubensha.store.order.dto.RefundDTO;
import com.jubensha.store.order.entity.Order;
import com.jubensha.store.order.entity.OrderPlayer;
import com.jubensha.store.order.entity.PaymentRecord;
import com.jubensha.store.order.entity.RefundRecord;
import com.jubensha.store.order.enums.OrderEvent;
import com.jubensha.store.order.enums.OrderStatus;
import com.jubensha.store.order.enums.OrderType;
import com.jubensha.store.order.enums.PayChannel;
import com.jubensha.store.order.enums.PaymentStatus;
import com.jubensha.store.order.event.OrderCancelledEvent;
import com.jubensha.store.order.event.OrderPaidEvent;
import com.jubensha.store.order.mapper.OrderMapper;
import com.jubensha.store.order.mapper.OrderPlayerMapper;
import com.jubensha.store.order.mapper.PaymentRecordMapper;
import com.jubensha.store.order.mapper.RefundRecordMapper;
import com.jubensha.store.order.service.payment.MockPaymentGateway;
import com.jubensha.store.order.service.payment.PaymentGateway;
import com.jubensha.store.order.service.payment.PaymentGatewayFactory;
import com.jubensha.store.order.service.settlement.SettlementContext;
import com.jubensha.store.order.service.settlement.SettlementContextBuilder;
import com.jubensha.store.order.service.settlement.SettlementEngine;
import com.jubensha.store.order.statemachine.OrderStateMachine;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.jubensha.store.order.vo.CheckinResultVO;
import com.jubensha.store.order.vo.OrderDetailVO;
import com.jubensha.store.order.vo.OrderPlayerVO;
import com.jubensha.store.order.vo.OrderVO;
import com.jubensha.store.order.vo.PayResultVO;
import com.jubensha.store.order.vo.PaymentVO;
import com.jubensha.store.order.vo.RefundVO;
import com.jubensha.store.order.vo.SettlementVO;
import com.jubensha.store.script.entity.Script;
import com.jubensha.store.script.mapper.ScriptMapper;
import com.jubensha.store.session.entity.PlaySession;
import com.jubensha.store.session.mapper.PlaySessionMapper;
import com.jubensha.store.system.enums.MessageType;
import com.jubensha.store.system.service.MessageService;
import com.jubensha.store.system.service.SystemConfigService;
import com.jubensha.store.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 订单服务：试算、下单、支付、取消、退款、回调。
 *
 * <p><b>幂等设计（三层）：</b></p>
 * <ol>
 *   <li>接口层：{@code @Idempotent} + Redis SETNX（X-Idem-Key）</li>
 *   <li>存储层：od_payment_record.idempotent_key 唯一索引</li>
 *   <li>业务层：状态机前置校验（已支付订单不允许再次支付）</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderMapper orderMapper;
    private final OrderPlayerMapper orderPlayerMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final RefundRecordMapper refundRecordMapper;
    private final ScriptGroupMapper scriptGroupMapper;
    private final GroupMemberMapper groupMemberMapper;
    private final ScriptMapper scriptMapper;
    private final PlaySessionMapper playSessionMapper;
    private final ReviewMapper reviewMapper;
    private final SysUserMapper sysUserMapper;
    private final MemberLevelMapper memberLevelMapper;

    private final SettlementEngine settlementEngine;
    private final SettlementContextBuilder contextBuilder;
    private final MemberService memberService;
    private final CouponService couponService;
    private final MessageService messageService;
    private final SystemConfigService configService;
    private final OrderStateMachine orderStateMachine;
    private final com.jubensha.store.order.service.payment.PaymentGatewayFactory paymentGatewayFactory;
    private final DistributedLock distributedLock;
    private final ApplicationEventPublisher eventPublisher;

    // ==================== 试算 ====================

    /**
     * 结算试算（不落库）：用于下单前/支付前展示"原价 → 折扣 → 券 → 积分 → 应付"。
     */
    public SettlementVO preview(OrderPreviewDTO dto, Long userId) {
        BigDecimal unitPrice = null;
        Integer players = dto.getPlayerCount();
        if (dto.getGroupId() != null) {
            ScriptGroup group = scriptGroupMapper.selectById(dto.getGroupId());
            if (group != null) {
                unitPrice = group.getPricePerPerson();
            }
        }
        SettlementContext context = contextBuilder.build(userId, dto.getScriptId(), players, unitPrice,
                dto.getMemberCouponId(), dto.getPointsUsed(), true);
        return settlementEngine.settle(context);
    }

    // ==================== 下单 ====================

    @Transactional(rollbackFor = Exception.class)
    public OrderDetailVO create(OrderCreateDTO dto, Long userId) {
        Script script = scriptMapper.selectById(dto.getScriptId());
        if (script == null) {
            throw new BizException(ErrorCode.SCRIPT_NOT_FOUND);
        }
        if (!dto.isSkipPlayerCountCheck()) {
            validatePlayerCount(script, dto.getPlayerCount());
        }

        // 防重复下单兜底：X-Idem-Key 由前端生成，双击/网络重试时可能带的是新 key，
        // 幂等切面拦不住。这里再按「同用户 + 同一拼局/场次 + 仍未过期」判一次，
        // 命中就直接返回那张待支付订单，不新建。
        Order pending = findPendingOrder(dto, userId);
        if (pending != null) {
            log.info("复用未支付订单 orderNo={} userId={} groupId={} sessionId={}",
                    pending.getOrderNo(), userId, dto.getGroupId(), dto.getSessionId());
            return detail(pending.getId(), userId, false);
        }

        BigDecimal unitPrice = script.getPrice();
        String sessionStart = null;
        if (dto.getGroupId() != null) {
            ScriptGroup group = scriptGroupMapper.selectById(dto.getGroupId());
            if (group != null) {
                unitPrice = group.getPricePerPerson();
            }
        }
        SettlementContext context = contextBuilder.build(userId, dto.getScriptId(), dto.getPlayerCount(),
                unitPrice, dto.getMemberCouponId(), dto.getPointsUsed(), false);
        SettlementVO settlement = settlementEngine.settle(context);
        if (context.getCouponRejectedReason() != null && dto.getMemberCouponId() != null) {
            throw new BizException(ErrorCode.PARAM_ERROR, context.getCouponRejectedReason());
        }

        Member member = memberService.findByUserId(userId);
        Order order = new Order();
        order.setOrderNo(IdGenerator.next(IdGenerator.ORDER));
        order.setUserId(userId);
        order.setMemberId(member == null ? null : member.getId());
        order.setOrderType(dto.getOrderType() == null ? OrderType.GROUP
                : OrderType.valueOf(dto.getOrderType().toUpperCase()));
        order.setGroupId(dto.getGroupId());
        order.setScriptId(dto.getScriptId());
        order.setSessionId(dto.getSessionId());
        order.setContactName(dto.getContactName());
        order.setContactPhone(dto.getContactPhone());
        order.setPlayerCount(dto.getPlayerCount());
        order.setUnitPrice(unitPrice);
        order.setTotalAmount(settlement.getTotalAmount());
        order.setLevelDiscount(settlement.getLevelDiscount());
        order.setCouponAmount(settlement.getCouponAmount());
        order.setPointsDeduct(settlement.getPointsDeduct());
        order.setPromotionAmount(settlement.getPromotionAmount());
        order.setPayAmount(settlement.getPayAmount());
        order.setPaidAmount(MoneyUtils.ZERO);
        order.setRefundAmount(MoneyUtils.ZERO);
        order.setMemberCouponId(dto.getMemberCouponId());
        order.setPointsUsed(settlement.getPointsUsed());
        order.setPointsEarned(0);
        order.setStatus(OrderStatus.PENDING_PAY);
        order.setExpireAt(LocalDateTime.now()
                .plusMinutes(configService.getInt("order.pay.timeout.minutes", 15)));
        if (dto.getSessionId() != null) {
            PlaySession session = playSessionMapper.selectById(dto.getSessionId());
            order.setSessionStartTime(session == null ? null : session.getStartTime());
        }
        order.setRemark(dto.getRemark());
        orderMapper.insert(order);

        // 玩家明细：优先使用前端提交的名单，否则用联系人补齐
        List<OrderPlayerDTO> players = dto.getPlayers();
        if (players == null || players.isEmpty()) {
            players = new ArrayList<>();
            OrderPlayerDTO leader = new OrderPlayerDTO();
            leader.setPlayerName(dto.getContactName());
            leader.setPhone(dto.getContactPhone());
            leader.setSeatNo("A1");
            leader.setLeader(true);
            players.add(leader);
        }
        int index = 1;
        for (OrderPlayerDTO playerDto : players) {
            OrderPlayer player = new OrderPlayer();
            player.setOrderId(order.getId());
            player.setUserId(index == 1 ? userId : null);
            player.setPlayerName(playerDto.getPlayerName());
            player.setPhone(playerDto.getPhone());
            player.setSeatNo(playerDto.getSeatNo() == null ? "A" + index : playerDto.getSeatNo());
            player.setIsLeader(Boolean.TRUE.equals(playerDto.getLeader()) || index == 1 ? 1 : 0);
            orderPlayerMapper.insert(player);
            index++;
        }
        log.info("订单创建成功 orderNo={} userId={} 应付={}", order.getOrderNo(), userId, order.getPayAmount());
        return detail(order.getId(), userId, false);
    }

    /** 查同一用户在同一拼局/场次下仍未过期的待支付订单（防重复下单） */
    private Order findPendingOrder(OrderCreateDTO dto, Long userId) {
        if (dto.getGroupId() == null && dto.getSessionId() == null) {
            return null;
        }
        return orderMapper.selectOne(Wrappers.<Order>lambdaQuery()
                .eq(Order::getUserId, userId)
                .eq(Order::getStatus, OrderStatus.PENDING_PAY)
                .eq(dto.getGroupId() != null, Order::getGroupId, dto.getGroupId())
                .eq(dto.getSessionId() != null, Order::getSessionId, dto.getSessionId())
                .gt(Order::getExpireAt, LocalDateTime.now())
                .orderByDesc(Order::getId)
                .last("limit 1"));
    }

    /** 为拼局成员补单（成团/锁局/转整车时调用；已有订单的成员自动跳过） */
    @Transactional(rollbackFor = Exception.class)
    public void createOrdersForGroup(ScriptGroup group, Script script, List<GroupMember> members) {
        for (GroupMember member : members) {
            createOrderForMember(group, script, member);
        }
    }

    /** 单个成员生成待支付订单：报名即下单，支付成功才算占位 */
    @Transactional(rollbackFor = Exception.class)
    public Order createOrderForMember(ScriptGroup group, Script script, GroupMember member) {
        if (member.getOrderId() != null) {
            return orderMapper.selectById(member.getOrderId());
        }
        SettlementContext context = contextBuilder.build(member.getUserId(), group.getScriptId(), 1,
                group.getPricePerPerson(), null, 0, false);
        SettlementVO settlement = settlementEngine.settle(context);
        Member memberInfo = memberService.findByUserId(member.getUserId());

        Order order = new Order();
        order.setOrderNo(IdGenerator.next(IdGenerator.ORDER));
        order.setUserId(member.getUserId());
        order.setMemberId(memberInfo == null ? null : memberInfo.getId());
        order.setOrderType(OrderType.GROUP);
        order.setGroupId(group.getId());
        order.setScriptId(group.getScriptId());
        order.setSessionId(group.getSessionId());
        order.setContactName(resolveNickname(member.getUserId()));
        order.setContactPhone("");
        order.setPlayerCount(1);
        order.setUnitPrice(group.getPricePerPerson());
        order.setTotalAmount(settlement.getTotalAmount());
        order.setLevelDiscount(settlement.getLevelDiscount());
        order.setCouponAmount(settlement.getCouponAmount());
        order.setPointsDeduct(settlement.getPointsDeduct());
        order.setPromotionAmount(settlement.getPromotionAmount());
        order.setPayAmount(settlement.getPayAmount());
        order.setPaidAmount(MoneyUtils.ZERO);
        order.setRefundAmount(MoneyUtils.ZERO);
        order.setPointsUsed(0);
        order.setPointsEarned(0);
        order.setStatus(OrderStatus.PENDING_PAY);
        order.setExpireAt(LocalDateTime.now()
                .plusMinutes(configService.getInt("order.pay.timeout.minutes", 15)));
        order.setSessionStartTime(group.getStartTime());
        order.setRemark("拼局《" + script.getName() + "》自动生成");
        orderMapper.insert(order);

        member.setOrderId(order.getId());
        groupMemberMapper.updateById(member);
        messageService.send(member.getUserId(), MessageType.GROUP_FORMED, "请完成支付以锁定名额",
                "《" + script.getName() + "》" + group.getGroupNo() + " 已为你生成订单，请在 "
                        + order.getExpireAt().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                        + " 前完成支付，超时名额将自动释放。", group.getId());
        return order;
    }

    // ==================== 查询 ====================

    public PageResult<OrderVO> page(OrderQueryDTO query, Long currentUserId, boolean admin) {
        expireTimeoutOrders();
        LambdaQueryWrapper<Order> wrapper = Wrappers.<Order>lambdaQuery()
                .eq(query.getStatus() != null && !query.getStatus().isBlank(), Order::getStatus,
                        query.getStatus() == null ? null : OrderStatus.valueOf(query.getStatus().toUpperCase()))
                .like(query.getOrderNo() != null && !query.getOrderNo().isBlank(), Order::getOrderNo, query.getOrderNo())
                .ge(query.getStartDate() != null, Order::getCreatedAt,
                        query.getStartDate() == null ? null : query.getStartDate().atStartOfDay())
                .lt(query.getEndDate() != null, Order::getCreatedAt,
                        query.getEndDate() == null ? null : query.getEndDate().plusDays(1).atStartOfDay());
        // 退款/售后：退款中（审核未完）、已退款，或发生过部分退款
        if (Boolean.TRUE.equals(query.getAfterSale())) {
            wrapper.and(w -> w.in(Order::getStatus, OrderStatus.REFUNDING, OrderStatus.REFUNDED)
                    .or().gt(Order::getRefundAmount, BigDecimal.ZERO));
        }
        if (Boolean.TRUE.equals(query.getMine()) || !admin) {
            wrapper.eq(Order::getUserId, currentUserId);
        } else if (query.getUserId() != null) {
            wrapper.eq(Order::getUserId, query.getUserId());
        }
        wrapper.orderByDesc(Order::getId);
        Page<Order> page = orderMapper.selectPage(query.toPage(Order.class, "id"), wrapper);
        List<OrderVO> records = assembleList(page.getRecords());
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public OrderDetailVO detail(Long id, Long currentUserId, boolean admin) {
        Order order = require(id);
        if (!admin && !Objects.equals(order.getUserId(), currentUserId)) {
            throw new BizException(ErrorCode.ORDER_NOT_BELONG_TO_USER);
        }
        OrderDetailVO vo = new OrderDetailVO();
        OrderVO base = assembleList(List.of(order)).get(0);
        org.springframework.beans.BeanUtils.copyProperties(base, vo);
        vo.setLevelDiscount(order.getLevelDiscount());
        vo.setCouponAmount(order.getCouponAmount());
        vo.setPointsDeduct(order.getPointsDeduct());
        vo.setPointsUsed(order.getPointsUsed());
        vo.setPointsEarned(order.getPointsEarned());
        vo.setRemark(order.getRemark());
        vo.setCancelReason(order.getCancelReason());
        vo.setCancelledAt(order.getCancelledAt());
        vo.setFinishedAt(order.getFinishedAt());
        if (order.getMemberCouponId() != null) {
            vo.setCouponName(couponService.mine(order.getUserId(), null, new PageQuery()).getRecords().stream()
                    .filter(c -> c.getId().equals(order.getMemberCouponId()))
                    .map(c -> c.getName()).findFirst().orElse("优惠券"));
        }
        vo.setPlayers(orderPlayerMapper.selectList(Wrappers.<OrderPlayer>lambdaQuery()
                        .eq(OrderPlayer::getOrderId, id)).stream().map(player -> {
                    OrderPlayerVO playerVo = new OrderPlayerVO();
                    playerVo.setId(player.getId());
                    playerVo.setPlayerName(player.getPlayerName());
                    playerVo.setPhone(player.getPhone());
                    playerVo.setSeatNo(player.getSeatNo());
                    playerVo.setLeader(player.getIsLeader() != null && player.getIsLeader() == 1);
                    return playerVo;
                }).toList());
        vo.setPayments(paymentRecordMapper.selectList(Wrappers.<PaymentRecord>lambdaQuery()
                        .eq(PaymentRecord::getOrderId, id).orderByDesc(PaymentRecord::getId)).stream()
                .map(this::toPaymentVo).toList());
        vo.setRefunds(refundRecordMapper.selectList(Wrappers.<RefundRecord>lambdaQuery()
                        .eq(RefundRecord::getOrderId, id).orderByDesc(RefundRecord::getId)).stream()
                .map(this::toRefundVo).toList());
        return vo;
    }

    public PageResult<PaymentVO> payments(Long orderId, PageQuery query) {
        Page<PaymentRecord> page = paymentRecordMapper.selectPage(query.toPage(PaymentRecord.class, "id"),
                Wrappers.<PaymentRecord>lambdaQuery().eq(PaymentRecord::getOrderId, orderId)
                        .orderByDesc(PaymentRecord::getId));
        return PageResult.of(page, this::toPaymentVo);
    }

    // ==================== 支付 ====================

    /**
     * 发起支付。幂等：同一订单重复支付会被状态机拦截，返回 40003 而不是重复扣款。
     *
     * <p>余额支付无外部网关，同步扣款并直接结算；第三方渠道只做「预下单 + 落 PENDING 流水」，
     * 订单仍停留在待支付，真正的成功以网关异步回调（{@link #handleCallback}）为准。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public PayResultVO pay(Long orderId, PayDTO dto, Long userId) {
        String lockKey = "jbs:lock:order:" + orderId;
        return distributedLock.executeWithLock(lockKey, 5, 20, () -> doPay(orderId, dto, userId));
    }

    @Override
    public String activePayChannel() {
        return paymentGatewayFactory.activeChannel();
    }

    private PayResultVO doPay(Long orderId, PayDTO dto, Long userId) {
        Order order = require(orderId);
        if (!Objects.equals(order.getUserId(), userId)) {
            throw new BizException(ErrorCode.ORDER_NOT_BELONG_TO_USER);
        }
        if (order.getStatus() == OrderStatus.PAID || order.getStatus() == OrderStatus.COMPLETED) {
            throw new BizException(ErrorCode.ORDER_ALREADY_PAID);
        }
        if (order.getStatus() != OrderStatus.PENDING_PAY) {
            throw new BizException(ErrorCode.ORDER_STATUS_ILLEGAL,
                    "订单当前状态为「" + order.getStatus().getLabel() + "」，无法支付");
        }
        if (order.getExpireAt() != null && order.getExpireAt().isBefore(LocalDateTime.now())) {
            // 不在当前支付事务内取消：抛异常会回滚状态变更，交由超时定时任务统一关闭
            throw new BizException(ErrorCode.ORDER_EXPIRED);
        }

        PayChannel channel = parseChannel(dto.getPayType());

        // 支付前允许调整券与积分，重新结算
        boolean reSettled = dto.getMemberCouponId() != null || dto.getPointsUsed() != null;
        if (reSettled) {
            SettlementContext context = contextBuilder.build(userId, order.getScriptId(), order.getPlayerCount(),
                    order.getUnitPrice(), dto.getMemberCouponId(), dto.getPointsUsed(), false);
            SettlementVO settlement = settlementEngine.settle(context);
            if (context.getCouponRejectedReason() != null && dto.getMemberCouponId() != null) {
                throw new BizException(ErrorCode.PARAM_ERROR, context.getCouponRejectedReason());
            }
            order.setTotalAmount(settlement.getTotalAmount());
            order.setLevelDiscount(settlement.getLevelDiscount());
            order.setCouponAmount(settlement.getCouponAmount());
            order.setPointsDeduct(settlement.getPointsDeduct());
            order.setPromotionAmount(settlement.getPromotionAmount());
            order.setPayAmount(settlement.getPayAmount());
            order.setMemberCouponId(dto.getMemberCouponId());
            order.setPointsUsed(settlement.getPointsUsed());
        }

        BigDecimal payAmount = MoneyUtils.scale(order.getPayAmount());
        // 券/积分在支付时可能被改写：先落库，回调才能按同一金额与券做校验和核销
        if (reSettled) {
            orderMapper.updateById(order);
        }

        // 余额支付：无外部网关，同步扣款并直接结算
        if (channel == PayChannel.BALANCE) {
            if (order.getMemberId() == null) {
                Member member = memberService.findByUserId(userId);
                if (member == null) {
                    throw new BizException(ErrorCode.MEMBER_NOT_FOUND, "请先开通会员后再使用余额支付");
                }
                order.setMemberId(member.getId());
            }
            memberService.decrease(order.getMemberId(), payAmount, BalanceFlowType.CONSUME,
                    "ORDER", order.getId(), "订单 " + order.getOrderNo() + " 消费扣款", userId);
            PaymentRecord paid = savePaidPayment(order, payAmount);
            onPaidSuccess(order, channel, payAmount);
            return PayResultVO.paid(order, paid);
        }

        // 第三方渠道：预下单 + 落 PENDING 流水，订单保持待支付，等回调再结算
        PaymentGateway gateway = paymentGatewayFactory.resolve(channel);
        PaymentRecord exists = findPayment(payKey(order));
        if (exists != null && exists.getStatus() == PaymentStatus.SUCCESS) {
            throw new BizException(ErrorCode.ORDER_ALREADY_PAID);
        }
        // 同一订单重复发起：金额未变且已有交易号时复用，避免在网关重复下单
        boolean reuse = exists != null && exists.getStatus() == PaymentStatus.PENDING
                && exists.getThirdPartyNo() != null
                && MoneyUtils.scale(exists.getAmount()).compareTo(payAmount) == 0;
        String tradeNo = reuse ? exists.getThirdPartyNo() : gateway.prepay(order.getOrderNo(), payAmount);
        PaymentRecord pending = savePendingPayment(order, channel, payAmount, tradeNo);
        log.info("订单发起支付 orderNo={} 渠道={} 流水={} 金额={} 交易号={}",
                order.getOrderNo(), channel, pending.getPaymentNo(), payAmount, tradeNo);
        return PayResultVO.pending(order, pending);
    }

    /**
     * 支付回调。真实网关重复推送、网络重试都只会生效一次。
     *
     * <p>幂等三层：接口层唯一索引 + 流水 PENDING→SUCCESS 条件更新 + 订单状态前置校验。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public void handleCallback(PaymentCallbackDTO dto) {
        applyCallback(dto);
    }

    /**
     * 模拟支付确认：本地演示用。
     *
     * <p>不复制任何业务代码：生成合法签名后直接走 {@link #applyCallback}，与真实网关回调同一路径。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public void mockConfirm(String paymentNo, Long userId) {
        PaymentRecord payment = paymentRecordMapper.selectOne(Wrappers.<PaymentRecord>lambdaQuery()
                .eq(PaymentRecord::getPaymentNo, paymentNo).last("limit 1"));
        if (payment == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "支付流水不存在");
        }
        Order order = require(payment.getOrderId());
        if (!Objects.equals(order.getUserId(), userId)) {
            throw new BizException(ErrorCode.ORDER_NOT_BELONG_TO_USER);
        }
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return;
        }
        if (order.getStatus() != OrderStatus.PENDING_PAY) {
            throw new BizException(ErrorCode.ORDER_STATUS_ILLEGAL,
                    "订单当前状态为「" + order.getStatus().getLabel() + "」，无需再次支付");
        }
        PaymentGateway gateway = paymentGatewayFactory.resolve(PayChannel.MOCK);
        if (!(gateway instanceof MockPaymentGateway mockGateway)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "当前非模拟支付环境，无法使用本地确认");
        }
        BigDecimal amount = MoneyUtils.scale(payment.getAmount());
        PaymentCallbackDTO callback = new PaymentCallbackDTO();
        callback.setOrderNo(order.getOrderNo());
        callback.setIdempotentKey(payment.getIdempotentKey());
        callback.setThirdPartyNo(payment.getThirdPartyNo());
        callback.setAmount(amount);
        callback.setChannel(PayChannel.MOCK.getCode());
        callback.setStatus("SUCCESS");
        callback.setSign(mockGateway.sign(order.getOrderNo(), amount, payment.getIdempotentKey()));
        applyCallback(callback);
    }

    /**
     * 回调核心：验签 → 幂等判定 → 流水 PENDING→SUCCESS → 订单结算。
     */
    private void applyCallback(PaymentCallbackDTO dto) {
        Order order = orderMapper.selectOne(Wrappers.<Order>lambdaQuery()
                .eq(Order::getOrderNo, dto.getOrderNo()).last("limit 1"));
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        BigDecimal amount = dto.getAmount() == null
                ? MoneyUtils.scale(order.getPayAmount()) : MoneyUtils.scale(dto.getAmount());
        PayChannel channel = dto.getChannel() == null ? PayChannel.MOCK : parseChannel(dto.getChannel());

        // 1) 验签先行：失败直接抛错，本方法内此时尚未产生任何写入
        if (!paymentGatewayFactory.resolve(channel)
                .verifySign(order.getOrderNo(), amount, dto.getIdempotentKey(), dto.getSign())) {
            throw new BizException(ErrorCode.ORDER_CALLBACK_SIGN_ERROR);
        }
        // 2) 回调金额必须与订单应付一致
        if (amount.compareTo(MoneyUtils.scale(order.getPayAmount())) != 0) {
            throw new BizException(ErrorCode.ORDER_PAY_AMOUNT_ERROR);
        }
        // 3) 幂等：已成功的流水直接返回，不做任何副作用
        PaymentRecord payment = findPayment(dto.getIdempotentKey());
        if (payment != null && payment.getStatus() == PaymentStatus.SUCCESS) {
            log.info("[支付回调] 幂等命中，忽略重复回调 key={}", dto.getIdempotentKey());
            return;
        }
        if (order.getStatus() == OrderStatus.PAID || order.getStatus() == OrderStatus.COMPLETED) {
            log.info("[支付回调] 订单已支付，忽略 orderNo={}", dto.getOrderNo());
            return;
        }
        // 4) 没有预创建流水时，退化为按订单最近一条 PENDING 流水兜底，再退化为补插
        if (payment == null) {
            payment = paymentRecordMapper.selectOne(Wrappers.<PaymentRecord>lambdaQuery()
                    .eq(PaymentRecord::getOrderId, order.getId())
                    .eq(PaymentRecord::getStatus, PaymentStatus.PENDING)
                    .orderByDesc(PaymentRecord::getId).last("limit 1"));
        }
        if (payment == null) {
            payment = newPaymentRecord(order, channel, amount, payKey(order));
            try {
                paymentRecordMapper.insert(payment);
            } catch (DuplicateKeyException e) {
                log.info("[支付回调] 并发重复回调已拦截 key={}", dto.getIdempotentKey());
                return;
            }
        }

        String callbackBody = com.jubensha.store.common.util.JsonUtils.toJson(dto);
        if ("FAIL".equalsIgnoreCase(dto.getStatus())) {
            paymentRecordMapper.update(null, Wrappers.<PaymentRecord>lambdaUpdate()
                    .set(PaymentRecord::getStatus, PaymentStatus.FAIL)
                    .set(PaymentRecord::getFailReason, "第三方返回支付失败")
                    .set(PaymentRecord::getCallbackBody, callbackBody)
                    .set(PaymentRecord::getCallbackAt, LocalDateTime.now())
                    .eq(PaymentRecord::getId, payment.getId())
                    .eq(PaymentRecord::getStatus, PaymentStatus.PENDING));
            log.info("[支付回调] 支付失败 orderNo={} key={}", dto.getOrderNo(), dto.getIdempotentKey());
            return;
        }

        // 5) 流水 PENDING → SUCCESS 条件更新：并发回调只有一次生效
        String thirdPartyNo = dto.getThirdPartyNo() == null ? payment.getThirdPartyNo() : dto.getThirdPartyNo();
        int affected = paymentRecordMapper.update(null, Wrappers.<PaymentRecord>lambdaUpdate()
                .set(PaymentRecord::getStatus, PaymentStatus.SUCCESS)
                .set(PaymentRecord::getChannel, channel)
                .set(PaymentRecord::getAmount, amount)
                .set(PaymentRecord::getThirdPartyNo, thirdPartyNo)
                .set(PaymentRecord::getCallbackBody, callbackBody)
                .set(PaymentRecord::getCallbackAt, LocalDateTime.now())
                .eq(PaymentRecord::getId, payment.getId())
                .in(PaymentRecord::getStatus, PaymentStatus.PENDING, PaymentStatus.FAIL));
        if (affected == 0) {
            log.info("[支付回调] 并发重复回调已拦截 key={}", dto.getIdempotentKey());
            return;
        }
        if (order.getStatus() != OrderStatus.PENDING_PAY) {
            // 订单已被超时/主动取消：钱已到账但不能结算，留痕待人工退款，避免网关无限重试
            paymentRecordMapper.update(null, Wrappers.<PaymentRecord>lambdaUpdate()
                    .set(PaymentRecord::getFailReason, "订单已关闭，需人工退款")
                    .eq(PaymentRecord::getId, payment.getId()));
            log.warn("[支付回调] 订单状态为 {}，已记录待人工退款 orderNo={}", order.getStatus(), order.getOrderNo());
            return;
        }
        onPaidSuccess(order, channel, amount);
    }

    // ==================== 支付流水落库 ====================

    /** 一单一条流水：由 od_payment_record.idempotent_key (uk_payment_idem) 保证 */
    private String payKey(Order order) {
        return "PAY_" + order.getOrderNo();
    }

    private PaymentRecord findPayment(String idempotentKey) {
        if (idempotentKey == null) {
            return null;
        }
        return paymentRecordMapper.selectOne(Wrappers.<PaymentRecord>lambdaQuery()
                .eq(PaymentRecord::getIdempotentKey, idempotentKey).last("limit 1"));
    }

    private PaymentRecord newPaymentRecord(Order order, PayChannel channel, BigDecimal amount, String idempotentKey) {
        PaymentRecord payment = new PaymentRecord();
        payment.setPaymentNo(IdGenerator.next(IdGenerator.PAYMENT));
        payment.setOrderId(order.getId());
        payment.setOrderNo(order.getOrderNo());
        payment.setChannel(channel);
        payment.setAmount(amount);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setIdempotentKey(idempotentKey);
        return payment;
    }

    /** 余额支付：流水直接落 SUCCESS（无外部回调） */
    private PaymentRecord savePaidPayment(Order order, BigDecimal amount) {
        String key = payKey(order);
        PaymentRecord payment = findPayment(key);
        boolean create = payment == null;
        if (create) {
            payment = newPaymentRecord(order, PayChannel.BALANCE, amount, key);
        }
        payment.setChannel(PayChannel.BALANCE);
        payment.setAmount(amount);
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setThirdPartyNo(null);
        payment.setCallbackAt(LocalDateTime.now());
        persistPayment(payment, create);
        return payment;
    }

    /** 第三方渠道：流水落 PENDING，等回调推进到 SUCCESS（复用同一行，失败重试也覆盖它） */
    private PaymentRecord savePendingPayment(Order order, PayChannel channel, BigDecimal amount, String tradeNo) {
        String key = payKey(order);
        PaymentRecord payment = findPayment(key);
        boolean create = payment == null;
        if (create) {
            payment = newPaymentRecord(order, channel, amount, key);
        }
        payment.setChannel(channel);
        payment.setAmount(amount);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setThirdPartyNo(tradeNo);
        persistPayment(payment, create);
        return payment;
    }

    private void persistPayment(PaymentRecord payment, boolean create) {
        try {
            if (create) {
                paymentRecordMapper.insert(payment);
            } else {
                paymentRecordMapper.updateById(payment);
            }
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.DUPLICATE_REQUEST, "该订单支付流水已存在");
        }
    }

    // ==================== 取消 / 退款 ====================

    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long orderId, String reason, Long operatorId, boolean admin) {
        Order order = require(orderId);
        if (!admin && !Objects.equals(order.getUserId(), operatorId)) {
            throw new BizException(ErrorCode.ORDER_NOT_BELONG_TO_USER);
        }
        cancelInternal(order, reason == null ? "用户主动取消" : reason, OrderEvent.CANCEL);
    }

    private void cancelInternal(Order order, String reason, OrderEvent event) {
        if (order.getStatus() != OrderStatus.PENDING_PAY) {
            throw new BizException(ErrorCode.ORDER_STATUS_ILLEGAL,
                    "订单当前状态为「" + order.getStatus().getLabel() + "」，无法取消");
        }
        order.setStatus(orderStateMachine.fire(order.getStatus(), event));
        order.setCancelReason(reason);
        order.setCancelledAt(LocalDateTime.now());
        orderMapper.updateById(order);
        couponService.release(order.getId());
        eventPublisher.publishEvent(new OrderCancelledEvent(order.getId(), order.getUserId(), order.getGroupId(), false));
    }

    /**
     * 退款：按「开场前 N 小时免费取消，超出按比例收违约金」规则计算。
     *
     * @param staff true=门店/客服操作（可用 order:refund，可指定退款金额、可部分退）
     *              false=用户自助申请（order:refund:apply，只能退自己的订单、只能全额、开场后不可退）
     */
    @Transactional(rollbackFor = Exception.class)
    public RefundVO refund(Long orderId, RefundDTO dto, Long operatorId, boolean staff, boolean chargePenalty) {
        Order order = require(orderId);
        if (!staff) {
            if (operatorId == null || !operatorId.equals(order.getUserId())) {
                throw new BizException(ErrorCode.FORBIDDEN, "无权操作该订单");
            }
            LocalDateTime sessionStartForCheck = order.getSessionStartTime();
            if (sessionStartForCheck != null && !LocalDateTime.now().isBefore(sessionStartForCheck)) {
                throw new BizException(ErrorCode.ORDER_STATUS_ILLEGAL, "场次已开场，请联系门店处理退款");
            }
        }
        if (!order.getStatus().paid()) {
            throw new BizException(ErrorCode.ORDER_STATUS_ILLEGAL, "仅已支付订单可退款");
        }
        // 已完成订单不允许任何退款（整单退状态机无此迁移，部分退会导致券/积分/统计反复错乱）
        if (order.getStatus() == OrderStatus.COMPLETED) {
            throw new BizException(ErrorCode.ORDER_STATUS_ILLEGAL, "已完成订单不支持退款，如有问题请联系门店");
        }
        // 玩家自助退款已下线：统一走 POST /refund-requests（提交申请 -> 门店审核 -> 系统退款）。
        // 本接口仅保留给门店/客服（staff=true）与审核通过路径（RefundRequestService.review 调用），
        // 防止玩家绕过审核直接退款。玩家调用时给明确引导。
        if (!staff) {
            throw new BizException(ErrorCode.ORDER_STATUS_ILLEGAL, "请通过订单页的「申请退款」提交退款申请");
        }
        BigDecimal paid = MoneyUtils.nullToZero(order.getPaidAmount());
        BigDecimal refunded = MoneyUtils.nullToZero(order.getRefundAmount());
        BigDecimal refundable = MoneyUtils.subtract(paid, refunded);
        if (!MoneyUtils.isPositive(refundable)) {
            throw new BizException(ErrorCode.ORDER_REFUND_EXCEED);
        }
        // 退款金额只信服务端：门店可指定金额（部分退款），用户自助一律按可退全额
        BigDecimal amount = (staff && dto.getAmount() != null)
                ? MoneyUtils.scale(dto.getAmount())
                : refundable;
        if (amount.compareTo(refundable) > 0) {
            throw new BizException(ErrorCode.ORDER_REFUND_EXCEED);
        }

        int freeHours = configService.getInt("order.cancel.free.hours", 24);
        BigDecimal feeRate = configService.getDecimal("order.cancel.fee.rate", new BigDecimal("0.30"));
        BigDecimal fee = MoneyUtils.ZERO;
        LocalDateTime sessionStart = order.getSessionStartTime();
        if (chargePenalty && sessionStart != null
                && LocalDateTime.now().isAfter(sessionStart.minusHours(freeHours))) {
            fee = MoneyUtils.min(MoneyUtils.multiply(amount, feeRate), amount);
        }
        BigDecimal actualRefund = MoneyUtils.subtract(amount, fee);

        PaymentRecord payment = paymentRecordMapper.selectOne(Wrappers.<PaymentRecord>lambdaQuery()
                .eq(PaymentRecord::getOrderId, orderId)
                .eq(PaymentRecord::getStatus, PaymentStatus.SUCCESS)
                .orderByDesc(PaymentRecord::getId).last("limit 1"));

        RefundRecord record = new RefundRecord();
        record.setRefundNo(IdGenerator.next(IdGenerator.REFUND));
        record.setOrderId(orderId);
        record.setPaymentId(payment == null ? null : payment.getId());
        record.setAmount(actualRefund);
        record.setFee(fee);
        record.setReason(dto.getReason());
        record.setStatus(PaymentStatus.SUCCESS);
        record.setChannel(payment == null ? PayChannel.BALANCE : payment.getChannel());
        record.setOperatorId(operatorId);
        record.setRefundedAt(LocalDateTime.now());
        refundRecordMapper.insert(record);

        // 余额支付原路退回本金（扣除违约金）
        if (record.getChannel() == PayChannel.BALANCE && order.getMemberId() != null) {
            memberService.increase(order.getMemberId(), actualRefund, MoneyUtils.ZERO, BalanceFlowType.REFUND,
                    "ORDER", orderId, "订单 " + order.getOrderNo() + " 退款（违约金 " + fee.toPlainString() + "）", operatorId);
        }
        // 第三方支付（mock/wechat）：调用网关原路退款；失败抛异常会回滚整个退款事务，保证状态一致
        if (record.getChannel() != PayChannel.BALANCE && payment != null) {
            paymentGatewayFactory.resolve(record.getChannel())
                    .refund(order.getOrderNo(), actualRefund, payment.getThirdPartyNo());
        }
        order.setRefundAmount(MoneyUtils.add(refunded, actualRefund));
        // 用「本次申请是否覆盖了全部可退基数」判定整单退完，而不是比实退金额：
        // 违约金会让实退 < 实付，比实退金额会导致订单永远停在 PAID，名额不释放、还能反复申请退款
        boolean fullRefund = amount.compareTo(refundable) >= 0;
        if (fullRefund) {
            order.setStatus(orderStateMachine.fire(order.getStatus(), OrderEvent.REFUND));
        }
        order.setCancelReason(dto.getReason());
        orderMapper.updateById(order);

        // 退还积分：退还抵扣积分，扣回赠送积分
        if (order.getMemberId() != null) {
            if (order.getPointsUsed() != null && order.getPointsUsed() > 0) {
                memberService.changePoints(order.getMemberId(), PointsFlowType.REFUND, order.getPointsUsed(),
                        "ORDER", orderId, "订单退款退还抵扣积分", operatorId);
            }
            if (order.getPointsEarned() != null && order.getPointsEarned() > 0) {
                memberService.changePoints(order.getMemberId(), PointsFlowType.ADJUST, -order.getPointsEarned(),
                        "ORDER", orderId, "订单退款扣回赠送积分", operatorId);
            }
        }
        // 优惠券只在整单退时释放：部分退款退回整张券会导致券被白嫖
        if (fullRefund) {
            couponService.release(orderId);
        }
        // 整单退：回退场次座位/营收与会员累计消费/到店次数，保证上座率与统计口径正确
        if (fullRefund) {
            if (order.getSessionId() != null) {
                PlaySession session = playSessionMapper.selectById(order.getSessionId());
                if (session != null) {
                    session.setSeatSold(Math.max(
                            (session.getSeatSold() == null ? 0 : session.getSeatSold()) - nz(order.getPlayerCount()), 0));
                    session.setRevenueAmount(MoneyUtils.subtract(
                            MoneyUtils.nullToZero(session.getRevenueAmount()), actualRefund).max(BigDecimal.ZERO));
                    playSessionMapper.updateById(session);
                }
            }
            if (order.getMemberId() != null) {
                memberService.deductConsume(order.getMemberId(), paid);
            }
        }
        // 拼局订单退款必须发事件回收名额（onOrderCancelled），
        // 不能依赖 sessionStartTime（可能为 null 导致名额被永久占用）
        if (order.getGroupId() != null) {
            eventPublisher.publishEvent(new OrderCancelledEvent(orderId, order.getUserId(), order.getGroupId(), true));
        }
        messageService.send(order.getUserId(), MessageType.ORDER_REFUNDED, "退款已处理",
                "订单 " + order.getOrderNo() + " 已退款 " + actualRefund.toPlainString() + " 元"
                        + (fee.signum() > 0 ? "（扣除违约金 " + fee.toPlainString() + " 元）" : ""), orderId);
        log.info("订单退款 orderNo={} 退款={} 违约金={}", order.getOrderNo(), actualRefund, fee);
        return toRefundVo(record);
    }

    // ==================== 定时任务支撑 ====================

    /** 扫描超时未支付订单并关闭（由定时任务调用） */
    @Transactional(rollbackFor = Exception.class)
    public int expireTimeoutOrders() {
        List<Order> orders = orderMapper.selectList(Wrappers.<Order>lambdaQuery()
                .eq(Order::getStatus, OrderStatus.PENDING_PAY)
                .lt(Order::getExpireAt, LocalDateTime.now())
                .last("limit 200"));
        int count = 0;
        for (Order order : orders) {
            try {
                cancelInternal(order, "支付超时自动关闭", OrderEvent.TIMEOUT);
                count++;
            } catch (Exception e) {
                log.warn("关闭超时订单失败 orderNo={} err={}", order.getOrderNo(), e.getMessage());
            }
        }
        if (count > 0) {
            log.info("自动关闭超时订单 {} 笔", count);
        }
        return count;
    }

    /**
     * 核销入场：门店扫玩家二维码或输入 8 位码。
     *
     * <p>校验链：码存在 → 归属场次（可选）→ 已支付 → 未核销，任一步失败直接拒绝且不改数据。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public CheckinResultVO checkin(String code, Long sessionId, Long operatorId) {
        String normalized = code == null ? "" : code.trim().toUpperCase();
        if (normalized.startsWith("JBS:")) {
            normalized = normalized.substring(4).trim();
        }
        if (normalized.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "请填写核销码");
        }
        Order order = orderMapper.selectOne(Wrappers.<Order>lambdaQuery()
                .eq(Order::getCheckinCode, normalized)
                .last("limit 1"));
        if (order == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "核销码不存在，请核对后重试");
        }
        if (sessionId != null && !sessionId.equals(order.getSessionId())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "该订单不属于当前场次");
        }
        if (!order.getStatus().paid()) {
            throw new BizException(ErrorCode.ORDER_STATUS_ILLEGAL, "订单未支付，无法核销");
        }
        if (order.getCheckedInAt() != null) {
            throw new BizException(ErrorCode.ORDER_STATUS_ILLEGAL,
                    "该订单已于 " + order.getCheckedInAt().toLocalTime().withNano(0) + " 核销过");
        }
        order.setCheckedInAt(LocalDateTime.now());
        order.setCheckedInBy(operatorId);
        orderMapper.updateById(order);

        CheckinResultVO vo = new CheckinResultVO();
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        vo.setNickname(order.getContactName());
        vo.setPlayerCount(order.getPlayerCount());
        vo.setSessionId(order.getSessionId());
        vo.setCheckedInAt(order.getCheckedInAt());
        if (order.getScriptId() != null) {
            Script script = scriptMapper.selectById(order.getScriptId());
            vo.setScriptName(script == null ? null : script.getName());
        }
        if (order.getSessionId() != null) {
            PlaySession session = playSessionMapper.selectById(order.getSessionId());
            if (session != null) {
                vo.setSessionNo(session.getSessionNo());
                vo.setSessionStartTime(session.getStartTime());
                List<Order> siblings = orderMapper.selectList(Wrappers.<Order>lambdaQuery()
                        .eq(Order::getSessionId, order.getSessionId())
                        .in(Order::getStatus, OrderStatus.PAID, OrderStatus.COMPLETED));
                vo.setSessionPlayerCount(siblings.stream()
                        .mapToInt(o -> o.getPlayerCount() == null ? 0 : o.getPlayerCount()).sum());
                vo.setSessionCheckedCount((int) siblings.stream()
                        .filter(o -> o.getCheckedInAt() != null).count());
            }
        }
        log.info("订单核销 orderNo={} code={} operator={}", order.getOrderNo(), normalized, operatorId);
        return vo;
    }

    /**
     * 入场二维码（SVG）：内容 JBS:{核销码}，可直接内嵌到页面。
     * 仅订单本人或门店角色可取。
     */
    public String checkinQrcode(Long orderId, Long currentUserId, boolean staff) {
        Order order = require(orderId);
        if (!staff && !Objects.equals(order.getUserId(), currentUserId)) {
            throw new BizException(ErrorCode.ORDER_NOT_BELONG_TO_USER);
        }
        if (order.getCheckinCode() == null) {
            throw new BizException(ErrorCode.ORDER_STATUS_ILLEGAL, "订单支付后才会生成入场码");
        }
        return buildQrSvg("JBS:" + order.getCheckinCode(), 240);
    }

    /** 纯 SVG 输出，省掉前端二维码库依赖 */
    private String buildQrSvg(String content, int size) {
        try {
            java.util.Map<EncodeHintType, Object> hints = new java.util.HashMap<>();
            hints.put(EncodeHintType.MARGIN, 1);
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            // size=0 让 zxing 直接返回模块级矩阵（23x23），SVG 用 viewBox 放大，体积小且边缘锐利
            BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints);
            int dim = matrix.getWidth();
            StringBuilder sb = new StringBuilder(2048);
            sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 ").append(dim).append(' ')
                    .append(dim).append("\" width=\"").append(size).append("\" height=\"").append(size)
                    .append("\" shape-rendering=\"crispEdges\">")
                    .append("<rect width=\"").append(dim).append("\" height=\"").append(dim)
                    .append("\" fill=\"#ffffff\"/>");
            for (int y = 0; y < dim; y++) {
                int x = 0;
                while (x < dim) {
                    if (!matrix.get(x, y)) {
                        x++;
                        continue;
                    }
                    int start = x;
                    while (x < dim && matrix.get(x, y)) {
                        x++;
                    }
                    sb.append("<rect x=\"").append(start).append("\" y=\"").append(y)
                            .append("\" width=\"").append(x - start).append("\" height=\"1\" fill=\"#000000\"/>");
                }
            }
            return sb.append("</svg>").toString();
        } catch (Exception e) {
            log.error("生成核销二维码失败 content={}", content, e);
            throw new BizException(ErrorCode.SYSTEM_ERROR, "二维码生成失败，请稍后重试");
        }
    }

    /** 场次结束后把相关订单置为已完成 */
    @Transactional(rollbackFor = Exception.class)
    public int completeBySession(Long sessionId) {
        List<Order> orders = orderMapper.selectList(Wrappers.<Order>lambdaQuery()
                .eq(Order::getSessionId, sessionId)
                .eq(Order::getStatus, OrderStatus.PAID));
        int count = 0;
        for (Order order : orders) {
            order.setStatus(orderStateMachine.fire(order.getStatus(), OrderEvent.FINISH));
            order.setFinishedAt(LocalDateTime.now());
            orderMapper.updateById(order);
            count++;
        }
        return count;
    }

    // ==================== 内部方法 ====================

    /** 支付成功后的统一收尾：状态流转 + 实付金额 */
    private void settlePaidOrder(Order order, PayChannel channel) {
        order.setStatus(orderStateMachine.fire(order.getStatus(), OrderEvent.PAY));
        order.setPaidAmount(MoneyUtils.scale(order.getPayAmount()));
        order.setPayType(channel);
        order.setPayTime(LocalDateTime.now());
        if (order.getCheckinCode() == null) {
            order.setCheckinCode(generateCheckinCode());
        }
        orderMapper.updateById(order);
    }

    /** 去掉易混字符（0/O、1/I）的 8 位核销码，冲突时重试 */
    private static final char[] CHECKIN_ALPHABET =
            "23456789ABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();
    private static final java.security.SecureRandom CHECKIN_RANDOM = new java.security.SecureRandom();

    private String generateCheckinCode() {
        for (int attempt = 0; attempt < 8; attempt++) {
            StringBuilder sb = new StringBuilder(8);
            for (int i = 0; i < 8; i++) {
                sb.append(CHECKIN_ALPHABET[CHECKIN_RANDOM.nextInt(CHECKIN_ALPHABET.length)]);
            }
            String code = sb.toString();
            Long exists = orderMapper.selectCount(Wrappers.<Order>lambdaQuery().eq(Order::getCheckinCode, code));
            if (exists == null || exists == 0) {
                return code;
            }
        }
        throw new BizException(ErrorCode.SYSTEM_ERROR, "核销码生成失败，请重试");
    }

    /**
     * 支付成功后的完整收尾，余额同步支付与第三方回调共用。
     *
     * <p>结算 → 券核销 → 积分抵扣/赠送 → 累计消费 → 场次座位与营业额 → 站内消息 → 支付事件。</p>
     */
    private void onPaidSuccess(Order order, PayChannel channel, BigDecimal payAmount) {
        settlePaidOrder(order, channel);
        Long userId = order.getUserId();

        if (order.getMemberCouponId() != null) {
            couponService.use(order.getMemberCouponId(), order.getId(), userId);
        }
        if (order.getMemberId() != null && order.getPointsUsed() != null && order.getPointsUsed() > 0) {
            memberService.changePoints(order.getMemberId(), PointsFlowType.USE, -order.getPointsUsed(),
                    "ORDER", order.getId(), "订单 " + order.getOrderNo() + " 积分抵扣", userId);
        }
        // 消费赠送积分：实付 × 配置比例 × 等级倍率
        int earned = calculateEarnedPoints(order);
        if (earned > 0 && order.getMemberId() != null) {
            memberService.changePoints(order.getMemberId(), PointsFlowType.EARN, earned,
                    "ORDER", order.getId(), "订单 " + order.getOrderNo() + " 消费赠送", userId);
            order.setPointsEarned(earned);
            orderMapper.updateById(order);
        }
        memberService.accumulateConsume(order.getMemberId(), payAmount);

        // 场次座位数 + 营业额
        if (order.getSessionId() != null) {
            PlaySession session = playSessionMapper.selectById(order.getSessionId());
            if (session != null) {
                session.setSeatSold(Math.min((session.getSeatSold() == null ? 0 : session.getSeatSold())
                        + order.getPlayerCount(), session.getSeatTotal()));
                session.setRevenueAmount(MoneyUtils.add(session.getRevenueAmount(), payAmount));
                playSessionMapper.updateById(session);
            }
        }

        messageService.send(userId, MessageType.ORDER_PAID, "支付成功",
                "订单 " + order.getOrderNo() + " 已支付 " + payAmount.toPlainString() + " 元，记得准时到场哦。",
                order.getId());
        eventPublisher.publishEvent(new OrderPaidEvent(order.getId(), order.getOrderNo(), userId,
                order.getGroupId(), order.getScriptId(), order.getSessionId(), payAmount, order.getPlayerCount()));
        log.info("订单支付成功 orderNo={} 金额={} 渠道={}", order.getOrderNo(), payAmount, channel);
    }

    private int calculateEarnedPoints(Order order) {
        if (order.getMemberId() == null) {
            return 0;
        }
        BigDecimal rate = configService.getDecimal("member.points.rate", BigDecimal.ONE);
        Member member = memberService.requireMember(order.getMemberId());
        MemberLevel level = memberLevelMapper.selectById(member.getLevelId());
        BigDecimal levelRate = level == null || level.getPointsRate() == null ? BigDecimal.ONE : level.getPointsRate();
        return MoneyUtils.scale(order.getPayAmount()).multiply(rate).multiply(levelRate)
                .setScale(0, RoundingMode.DOWN).intValue();
    }

    private List<OrderVO> assembleList(List<Order> orders) {
        if (orders.isEmpty()) {
            return List.of();
        }
        Map<Long, Script> scripts = scriptMapper.selectBatchIds(orders.stream()
                        .map(Order::getScriptId).filter(Objects::nonNull).distinct().toList()).stream()
                .collect(Collectors.toMap(Script::getId, Function.identity(), (a, b) -> a));
        List<Long> orderIds = orders.stream().map(Order::getId).toList();
        Map<Long, Long> reviewed = reviewMapper.selectList(Wrappers.<Review>lambdaQuery()
                        .in(Review::getOrderId, orderIds)).stream()
                .collect(Collectors.groupingBy(Review::getOrderId, Collectors.counting()));
        LocalDateTime now = LocalDateTime.now();
        return orders.stream().map(order -> {
            OrderVO vo = new OrderVO();
            vo.setId(order.getId());
            vo.setOrderNo(order.getOrderNo());
            vo.setOrderType(order.getOrderType() == null ? null : order.getOrderType().getCode());
            vo.setOrderTypeLabel(order.getOrderType() == null ? null : order.getOrderType().getLabel());
            vo.setScriptId(order.getScriptId());
            vo.setGroupId(order.getGroupId());
            vo.setSessionId(order.getSessionId());
            vo.setContactName(order.getContactName());
            vo.setContactPhone(order.getContactPhone());
            vo.setPlayerCount(order.getPlayerCount());
            vo.setUnitPrice(order.getUnitPrice());
            vo.setTotalAmount(order.getTotalAmount());
            vo.setPromotionAmount(order.getPromotionAmount());
            vo.setPayAmount(order.getPayAmount());
            vo.setPaidAmount(order.getPaidAmount());
            vo.setRefundAmount(order.getRefundAmount());
            vo.setStatus(order.getStatus() == null ? null : order.getStatus().getCode());
            vo.setStatusLabel(order.getStatus() == null ? null : order.getStatus().getLabel());
            vo.setPayType(order.getPayType() == null ? null : order.getPayType().getCode());
            vo.setPayTypeLabel(order.getPayType() == null ? null : order.getPayType().getLabel());
            vo.setPayTime(order.getPayTime());
            vo.setExpireAt(order.getExpireAt());
            vo.setSessionStartTime(order.getSessionStartTime());
            vo.setCheckinCode(order.getCheckinCode());
            vo.setCheckedInAt(order.getCheckedInAt());
            vo.setCreatedAt(order.getCreatedAt());
            Script script = scripts.get(order.getScriptId());
            if (script != null) {
                vo.setScriptName(script.getName());
                vo.setScriptCover(script.getCover());
            }
            if (order.getStatus() == OrderStatus.PENDING_PAY && order.getExpireAt() != null) {
                vo.setRemainSeconds(Math.max(Duration.between(now, order.getExpireAt()).getSeconds(), 0));
            }
            vo.setCanPay(order.getStatus() == OrderStatus.PENDING_PAY);
            vo.setCanCancel(order.getStatus() == OrderStatus.PENDING_PAY);
            vo.setCanRefund(order.getStatus() == OrderStatus.PAID
                    && MoneyUtils.isPositive(MoneyUtils.subtract(order.getPaidAmount(), order.getRefundAmount())));
            vo.setCanReview(order.getStatus() == OrderStatus.COMPLETED
                    && !reviewed.containsKey(order.getId()));
            return vo;
        }).toList();
    }

    public Order require(Long id) {
        Order order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        return order;
    }

    public Order findByIdOrNull(Long id) {
        return id == null ? null : orderMapper.selectById(id);
    }

    private String resolveNickname(Long userId) {
        var user = sysUserMapper.selectById(userId);
        return user == null ? "玩家" : user.getNickname();
    }

    private void validatePlayerCount(Script script, Integer playerCount) {
        if (playerCount == null || playerCount < 1) {
            throw new BizException(ErrorCode.GROUP_PLAYER_COUNT_ILLEGAL);
        }
        if (script.getMinPlayers() != null && playerCount < script.getMinPlayers()
                && script.getMinPlayers().intValue() != script.getMaxPlayers()) {
            throw new BizException(ErrorCode.GROUP_PLAYER_COUNT_ILLEGAL,
                    "《" + script.getName() + "》需要 " + script.getMinPlayers() + "-" + script.getMaxPlayers()
                            + " 人，当前 " + playerCount + " 人");
        }
    }

    private PayChannel parseChannel(String code) {
        if (code == null || code.isBlank()) {
            return PayChannel.MOCK;
        }
        try {
            return PayChannel.valueOf(code.trim().toUpperCase());
        } catch (Exception e) {
            throw new BizException(ErrorCode.PARAM_ERROR, "不支持的支付方式: " + code);
        }
    }

    private PaymentVO toPaymentVo(PaymentRecord entity) {
        PaymentVO vo = new PaymentVO();
        vo.setId(entity.getId());
        vo.setPaymentNo(entity.getPaymentNo());
        vo.setChannel(entity.getChannel() == null ? null : entity.getChannel().getCode());
        vo.setChannelLabel(entity.getChannel() == null ? null : entity.getChannel().getLabel());
        vo.setAmount(entity.getAmount());
        vo.setStatus(entity.getStatus() == null ? null : entity.getStatus().getCode());
        vo.setStatusLabel(entity.getStatus() == null ? null : entity.getStatus().getLabel());
        vo.setThirdPartyNo(entity.getThirdPartyNo());
        vo.setCallbackAt(entity.getCallbackAt());
        vo.setCreatedAt(entity.getCreatedAt());
        return vo;
    }

    private RefundVO toRefundVo(RefundRecord entity) {
        RefundVO vo = new RefundVO();
        vo.setId(entity.getId());
        vo.setRefundNo(entity.getRefundNo());
        vo.setAmount(entity.getAmount());
        vo.setFee(entity.getFee());
        vo.setReason(entity.getReason());
        vo.setStatus(entity.getStatus() == null ? null : entity.getStatus().getCode());
        vo.setChannel(entity.getChannel() == null ? null : entity.getChannel().getCode());
        vo.setRefundedAt(entity.getRefundedAt());
        return vo;
    }

    /** null 安全的整数取值 */
    private static int nz(Integer value) {
        return value == null ? 0 : value;
    }
}
