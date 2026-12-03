package com.jubensha.store.group.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.jubensha.store.group.entity.GroupMember;
import com.jubensha.store.group.entity.ScriptGroup;
import com.jubensha.store.group.enums.GroupEvent;
import com.jubensha.store.group.enums.GroupMemberStatus;
import com.jubensha.store.group.enums.GroupStatus;
import com.jubensha.store.group.mapper.GroupMemberMapper;
import com.jubensha.store.group.mapper.ScriptGroupMapper;
import com.jubensha.store.group.statemachine.GroupStateMachine;
import com.jubensha.store.order.entity.Order;
import com.jubensha.store.order.mapper.OrderMapper;
import com.jubensha.store.system.enums.MessageType;
import com.jubensha.store.system.service.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 退款申请对拼局名额的影响。
 *
 * <p>用户一旦提交退款申请，即视为退出拼局：立刻释放名额给别人，成员标记为 REFUNDING。</p>
 * <ul>
 *   <li>REFUNDING 不占用名额、不在成员墙展示、joined=false，且禁止本人再次加入该局。</li>
 *   <li>审核通过真正退款时：REFUNDING → REFUNDED，名额不再重复扣减。</li>
 *   <li>撤回 / 审核拒绝时：REFUNDING → PAID，名额恢复（订单仍是已支付）。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GroupRefundSeatService {

    private final GroupMemberMapper groupMemberMapper;
    private final ScriptGroupMapper scriptGroupMapper;
    private final OrderMapper orderMapper;
    private final GroupStateMachine groupStateMachine;
    private final MessageService messageService;

    /** 退款申请提交：释放该玩家在拼局中的名额 */
    @Transactional(rollbackFor = Exception.class)
    public void releaseOnApply(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || order.getGroupId() == null) {
            return;
        }
        GroupMember member = findMember(order.getGroupId(), order.getUserId());
        if (member == null || member.getStatus() != GroupMemberStatus.PAID) {
            return;
        }
        ScriptGroup group = scriptGroupMapper.selectById(order.getGroupId());
        if (group == null) {
            return;
        }

        member.setStatus(GroupMemberStatus.REFUNDING);
        member.setQuitAt(LocalDateTime.now());
        groupMemberMapper.updateById(member);

        // currentPlayers = 当前占位人数（与 join()/quit() 口径一致）：让出名额 → 减 1
        group.setCurrentPlayers(Math.max(nz(group.getCurrentPlayers()) - 1, 0));
        group.setPaidPlayers(Math.max(nz(group.getPaidPlayers()) - 1, 0));
        if (group.getStatus() == GroupStatus.FORMED
                && nz(group.getCurrentPlayers()) < nz(group.getNeedPlayers())) {
            group.setStatus(groupStateMachine.fire(group.getStatus(), GroupEvent.MEMBER_DROP));
            group.setFormedAt(null);
        }
        scriptGroupMapper.updateById(group);

        log.info("退款申请释放拼局名额 groupNo={} userId={}", group.getGroupNo(), order.getUserId());
        messageService.send(group.getInitiatorId(), MessageType.GROUP_MEMBER_DROP, "有玩家申请退款退出拼局",
                "拼局 " + group.getGroupNo() + " 有成员申请退款，名额已释放（"
                        + group.getCurrentPlayers() + "/" + group.getNeedPlayers() + "），可继续招募。", group.getId());
    }

    /** 退款申请撤回 / 审核拒绝：订单回到 PAID，成员恢复占座 */
    @Transactional(rollbackFor = Exception.class)
    public void restoreOnReject(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || order.getGroupId() == null) {
            return;
        }
        GroupMember member = findMember(order.getGroupId(), order.getUserId());
        if (member == null || member.getStatus() != GroupMemberStatus.REFUNDING) {
            return;
        }
        ScriptGroup group = scriptGroupMapper.selectById(order.getGroupId());
        if (group == null || group.getStatus().finished() || group.getStatus() == GroupStatus.LOCKED) {
            return;
        }

        member.setStatus(GroupMemberStatus.PAID);
        member.setQuitAt(null);
        groupMemberMapper.updateById(member);

        // 撤回/拒绝：重新占用名额，加回来（与申请释放时的减 1 对应）；期间可能已被补位，做上限保护
        int need = nz(group.getNeedPlayers());
        int current = nz(group.getCurrentPlayers()) + 1;
        if (need > 0 && current > need) {
            current = need;
        }
        group.setCurrentPlayers(current);
        group.setPaidPlayers(nz(group.getPaidPlayers()) + 1);
        scriptGroupMapper.updateById(group);
        log.info("退款申请撤回/拒绝，恢复拼局名额 groupNo={} userId={}", group.getGroupNo(), order.getUserId());
        messageService.send(order.getUserId(), MessageType.REFUND_APPLY, "退款申请已撤回/拒绝",
                "拼局 " + group.getGroupNo() + " 的名额已恢复，可正常到场。", group.getId());
    }

    /** 审核通过并真正退款：成员转终态 REFUNDED（名额已在申请时释放） */
    @Transactional(rollbackFor = Exception.class)
    public void finalizeOnRefund(Long groupId, Long userId) {
        GroupMember member = findMember(groupId, userId);
        if (member == null || member.getStatus() != GroupMemberStatus.REFUNDING) {
            return;
        }
        member.setStatus(GroupMemberStatus.REFUNDED);
        groupMemberMapper.updateById(member);
        log.info("退款完成，拼局成员转 REFUNDED groupId={} userId={}", groupId, userId);
    }

    /** 当前用户是否因退款申请暂不可再加入该局（给 GroupDetailVO 展示用） */
    public boolean isRefunding(Long groupId, Long userId) {
        if (groupId == null || userId == null) return false;
        GroupMember member = findMember(groupId, userId);
        return member != null && member.getStatus() == GroupMemberStatus.REFUNDING;
    }

    private GroupMember findMember(Long groupId, Long userId) {
        return groupMemberMapper.selectOne(Wrappers.<GroupMember>lambdaQuery()
                .eq(GroupMember::getGroupId, groupId)
                .eq(GroupMember::getUserId, userId)
                .last("limit 1"));
    }

    private static int nz(Integer value) {
        return value == null ? 0 : value;
    }
}
