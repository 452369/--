package com.jubensha.store.order.service;

import com.jubensha.store.common.result.PageQuery;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.group.entity.GroupMember;
import com.jubensha.store.group.entity.ScriptGroup;
import com.jubensha.store.order.dto.OrderCreateDTO;
import com.jubensha.store.order.dto.OrderPreviewDTO;
import com.jubensha.store.order.dto.OrderQueryDTO;
import com.jubensha.store.order.dto.PayDTO;
import com.jubensha.store.order.dto.PaymentCallbackDTO;
import com.jubensha.store.order.dto.RefundDTO;
import com.jubensha.store.order.entity.Order;
import com.jubensha.store.order.vo.OrderDetailVO;
import com.jubensha.store.order.vo.OrderVO;
import com.jubensha.store.order.vo.PayResultVO;
import com.jubensha.store.order.vo.PaymentVO;
import com.jubensha.store.order.vo.RefundVO;
import com.jubensha.store.order.vo.SettlementVO;
import com.jubensha.store.script.entity.Script;
import java.util.List;

/**
 * OrderService 服务接口。
 */
public interface OrderService {

    SettlementVO preview(OrderPreviewDTO dto, Long userId);

    OrderDetailVO create(OrderCreateDTO dto, Long userId);

    void createOrdersForGroup(ScriptGroup group, Script script, List<GroupMember> members);

    PageResult<OrderVO> page(OrderQueryDTO query, Long currentUserId, boolean admin);

    OrderDetailVO detail(Long id, Long currentUserId, boolean admin);

    PageResult<PaymentVO> payments(Long orderId, PageQuery query);

    PayResultVO pay(Long orderId, PayDTO dto, Long userId);

    void handleCallback(PaymentCallbackDTO dto);

    /** 模拟支付确认：仅 app.pay.channel=mock 可用，内部生成合法签名后复用回调逻辑 */
    void mockConfirm(String paymentNo, Long userId);

    /** 当前激活的支付网关渠道（mock / wechat / NONE） */
    String activePayChannel();

    void cancel(Long orderId, String reason, Long operatorId, boolean admin);

    /**
     * 退款。
     *
     * @param staff         门店/客服操作（可指定金额、部分退款）
     * @param chargePenalty 是否按开场时间窗收违约金；拼局未成团解散时应传 false 全额退
     */
    RefundVO refund(Long orderId, RefundDTO dto, Long operatorId, boolean staff, boolean chargePenalty);

    /** 默认按规则收违约金 */
    default RefundVO refund(Long orderId, RefundDTO dto, Long operatorId, boolean staff) {
        return refund(orderId, dto, operatorId, staff, true);
    }

    /** 为单个成员生成待支付订单（报名即下单） */
    com.jubensha.store.order.entity.Order createOrderForMember(com.jubensha.store.group.entity.ScriptGroup group,
                                                               com.jubensha.store.script.entity.Script script,
                                                               com.jubensha.store.group.entity.GroupMember member);

    /** 核销入场：code 支持 8 位码或 JBS:XXXX 二维码内容；sessionId 非空时校验订单归属 */
    com.jubensha.store.order.vo.CheckinResultVO checkin(String code, Long sessionId, Long operatorId);

    /** 入场二维码 SVG（内容 JBS:{核销码}），仅本人或门店可取 */
    String checkinQrcode(Long orderId, Long currentUserId, boolean staff);

    int expireTimeoutOrders();

    int completeBySession(Long sessionId);

    Order require(Long id);

    Order findByIdOrNull(Long id);
}
