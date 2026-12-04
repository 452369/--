package com.jubensha.store.group.service.impl;

import com.jubensha.store.group.service.GroupService;
import com.jubensha.store.group.service.GroupRefundSeatService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.common.lock.DistributedLock;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.common.util.IdGenerator;
import com.jubensha.store.common.util.MoneyUtils;
import com.jubensha.store.group.dto.GroupCreateDTO;
import com.jubensha.store.group.dto.GroupQueryDTO;
import com.jubensha.store.group.entity.GroupMember;
import com.jubensha.store.group.entity.ScriptGroup;
import com.jubensha.store.group.enums.GroupEvent;
import com.jubensha.store.group.enums.GroupMemberRole;
import com.jubensha.store.group.enums.GroupMemberStatus;
import com.jubensha.store.group.enums.GroupStatus;
import com.jubensha.store.group.mapper.GroupMemberMapper;
import com.jubensha.store.group.mapper.ScriptGroupMapper;
import com.jubensha.store.group.statemachine.GroupStateMachine;
import com.jubensha.store.group.vo.GroupDetailVO;
import com.jubensha.store.group.vo.GroupMemberVO;
import com.jubensha.store.group.vo.GroupVO;
import com.jubensha.store.group.vo.SlotVO;
import com.jubensha.store.order.entity.Order;
import com.jubensha.store.order.enums.OrderStatus;
import com.jubensha.store.order.enums.OrderType;
import com.jubensha.store.order.event.OrderCancelledEvent;
import com.jubensha.store.order.event.OrderPaidEvent;
import com.jubensha.store.order.mapper.OrderMapper;
import com.jubensha.store.order.service.OrderService;
import com.jubensha.store.script.entity.Script;
import com.jubensha.store.script.service.ScriptService;
import com.jubensha.store.session.entity.PlaySession;
import com.jubensha.store.session.entity.Room;
import com.jubensha.store.session.entity.TimeSlot;
import com.jubensha.store.session.service.SessionService;
import com.jubensha.store.session.service.SessionTimeResolver;
import com.jubensha.store.system.enums.MessageType;
import com.jubensha.store.system.service.MessageService;
import com.jubensha.store.system.service.SystemConfigService;
import com.jubensha.store.user.entity.SysUser;
import com.jubensha.store.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 拼局服务：发起、报名、退出、成团、锁局、解散。
 *
 * <p>所有状态变更必须经过 {@link GroupStateMachine}，业务代码不得直接赋值状态。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GroupServiceImpl implements GroupService {

    private final ScriptGroupMapper scriptGroupMapper;
    private final GroupMemberMapper groupMemberMapper;
    private final OrderMapper orderMapper;
    private final SysUserMapper sysUserMapper;

    private final ScriptService scriptService;
    private final SessionService sessionService;
    private final OrderService orderService;
    private final MessageService messageService;
    private final SystemConfigService configService;
    private final SessionTimeResolver timeResolver;
    private final GroupStateMachine groupStateMachine;
    private final DistributedLock distributedLock;
    private final GroupRefundSeatService refundSeatService;

    // ==================== 发起拼局 ====================

    @Transactional(rollbackFor = Exception.class)
    public GroupDetailVO create(GroupCreateDTO dto, Long userId) {
        Script script = scriptService.requireBookable(dto.getScriptId());
        validatePlayers(script, dto.getPlayers());
        TimeSlot slot = timeResolver.requireSlot(dto.getTimeSlotId());
        LocalDateTime start = timeResolver.resolveStart(dto.getGroupDate(), slot);
        LocalDateTime end = timeResolver.resolveEnd(start, script.getDurationMinutes());
        if (start.isBefore(LocalDateTime.now())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "开局时间不能早于当前时间");
        }
        checkSlotFree(script.getId(), dto.getGroupDate(), dto.getTimeSlotId(), null);

        int minPlayers = Math.min(calcMinPlayers(dto.getPlayers()), dto.getPlayers());
        LocalDateTime deadline = calcDeadline(start);

        ScriptGroup group = new ScriptGroup();
        group.setGroupNo(IdGenerator.next(IdGenerator.GROUP));
        group.setScriptId(script.getId());
        group.setInitiatorId(userId);
        group.setGroupDate(dto.getGroupDate());
        group.setTimeSlotId(dto.getTimeSlotId());
        group.setStartTime(start);
        group.setEndTime(end);
        group.setRoomId(dto.getRoomId());
        group.setNeedPlayers(dto.getPlayers());
        group.setMinPlayers(minPlayers);
        group.setCurrentPlayers(1);
        group.setPaidPlayers(0);
        group.setPricePerPerson(script.getPrice());
        group.setStatus(GroupStatus.WAITING_FORMING);
        group.setAutoFullCar(dto.getAutoFullCar() == null ? 1 : (Boolean.TRUE.equals(dto.getAutoFullCar()) ? 1 : 0));
        group.setDeadlineAt(deadline);
        group.setRemark(dto.getRemark());
        scriptGroupMapper.insert(group);

        GroupMember leader = new GroupMember();
        leader.setGroupId(group.getId());
        leader.setUserId(userId);
        leader.setMemberRole(GroupMemberRole.LEADER);
        leader.setStatus(GroupMemberStatus.RESERVED);
        leader.setSeats(1);
        leader.setJoinedAt(LocalDateTime.now());
        groupMemberMapper.insert(leader);

        // 报名即下单：发起人立即拿到待支付订单，前端据此直接跳支付页
        orderService.createOrderForMember(group, script, leader);

        log.info("拼局创建成功 groupNo={} scriptId={} 目标人数={}", group.getGroupNo(), script.getId(), dto.getPlayers());
        return detail(group.getId(), userId);
    }

    // ==================== 查询 ====================

    public PageResult<GroupVO> page(GroupQueryDTO query, Long userId) {
        dissolveExpiredGroups();
        boolean explicitStatus = query.getStatus() != null && !query.getStatus().isBlank();
        LambdaQueryWrapper<ScriptGroup> wrapper = Wrappers.<ScriptGroup>lambdaQuery()
                .eq(explicitStatus, ScriptGroup::getStatus,
                        explicitStatus ? GroupStatus.valueOf(query.getStatus().toUpperCase()) : null)
                .eq(query.getScriptId() != null, ScriptGroup::getScriptId, query.getScriptId())
                .eq(query.getDate() != null, ScriptGroup::getGroupDate, query.getDate())
                .ge(ScriptGroup::getGroupDate, LocalDate.now().minusDays(1));
        if (!explicitStatus) {
            // 默认列表只保留「还没开场且有效」的拼局，避免已解散/已取消/过期场次占据前排
            wrapper.notIn(ScriptGroup::getStatus, GroupStatus.DISSOLVED, GroupStatus.CANCELLED)
                    .ge(ScriptGroup::getStartTime, LocalDateTime.now());
        }
        if (Boolean.TRUE.equals(query.getMine()) && userId != null) {
            List<Long> groupIds = groupMemberMapper.selectList(Wrappers.<GroupMember>lambdaQuery()
                            .eq(GroupMember::getUserId, userId)
                            .in(GroupMember::getStatus, GroupMemberStatus.RESERVED, GroupMemberStatus.JOINED, GroupMemberStatus.PAID)).stream()
                    .map(GroupMember::getGroupId).toList();
            if (groupIds.isEmpty()) {
                return PageResult.empty(query.currentPage(), query.pageSize());
            }
            wrapper.in(ScriptGroup::getId, groupIds);
        }
        // 默认排序：未满员的在前（离现在最近的开场时间优先），已满员的统一沉到底部；
        // 用布尔表达式 (current_players >= need_players) 升序实现，0=未满在前、1=已满在后。
        // 前端显式传排序时以传参为准，不干预。
        Page<ScriptGroup> page;
        if (query.getSortBy() == null || query.getSortBy().isBlank()) {
            page = new Page<>(query.currentPage(), query.pageSize());
            wrapper.last("ORDER BY (current_players >= need_players) ASC, start_time ASC");
        } else {
            page = query.toPage(ScriptGroup.class, "start_time");
        }
        page = scriptGroupMapper.selectPage(page, wrapper);
        // 列表也要展示成员头像：一次批量查，避免逐行查询
        Map<Long, List<GroupMemberVO>> memberMap = loadMembers(page.getRecords().stream()
                .map(ScriptGroup::getId).toList());
        PageResult<GroupVO> result = PageResult.of(page, group -> {
            GroupVO vo = toVo(group, userId, false);
            vo.setMembers(memberMap.getOrDefault(group.getId(), List.of()));
            return vo;
        });
        fillRoomNames(result.getRecords());
        return result;
    }

    /**
     * 批量加载成员并转 VO。
     * 已退出 / 已退款的成员不计入（不展示头像，也不占名额）。
     */
    private Map<Long, List<GroupMemberVO>> loadMembers(List<Long> groupIds) {
        if (groupIds == null || groupIds.isEmpty()) {
            return Map.of();
        }
        List<GroupMember> all = groupMemberMapper.selectList(Wrappers.<GroupMember>lambdaQuery()
                .in(GroupMember::getGroupId, groupIds)
                .notIn(GroupMember::getStatus, GroupMemberStatus.QUIT, GroupMemberStatus.REFUNDED,
                        GroupMemberStatus.REFUNDING, GroupMemberStatus.EXPIRED)
                .orderByAsc(GroupMember::getMemberRole, GroupMember::getJoinedAt));
        if (all.isEmpty()) {
            return Map.of();
        }
        Map<Long, SysUser> users = sysUserMapper.selectBatchIds(all.stream()
                        .map(GroupMember::getUserId).distinct().toList()).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));
        return all.stream().collect(Collectors.groupingBy(GroupMember::getGroupId,
                Collectors.mapping(member -> toMemberVo(member, users), Collectors.toList())));
    }

    private GroupMemberVO toMemberVo(GroupMember member, Map<Long, SysUser> users) {
        GroupMemberVO vo = new GroupMemberVO();
        vo.setUserId(member.getUserId());
        vo.setMemberRole(member.getMemberRole() == null ? null : member.getMemberRole().getCode());
        vo.setMemberRoleLabel(member.getMemberRole() == null ? null : member.getMemberRole().getLabel());
        vo.setStatus(member.getStatus() == null ? null : member.getStatus().getCode());
        vo.setStatusLabel(member.getStatus() == null ? null : member.getStatus().getLabel());
        vo.setOrderId(member.getOrderId());
        vo.setJoinedAt(member.getJoinedAt());
        vo.setLeader(member.getMemberRole() == GroupMemberRole.LEADER);
        SysUser user = users.get(member.getUserId());
        if (user != null) {
            vo.setNickname(user.getNickname());
            vo.setAvatar(user.getAvatar());
        }
        return vo;
    }

    /** 批量补房间名：房间只有几间，一次查全量比逐行查更划算 */
    private void fillRoomNames(List<? extends GroupVO> vos) {
        if (vos == null || vos.isEmpty()) {
            return;
        }
        Map<Long, String> names = sessionService.enabledRooms().stream()
                .collect(Collectors.toMap(Room::getId, Room::getName, (a, b) -> a));
        for (GroupVO vo : vos) {
            if (vo.getRoomId() != null) {
                vo.setRoomName(names.get(vo.getRoomId()));
            }
        }
    }

    public GroupDetailVO detail(Long id, Long userId) {
        ScriptGroup group = require(id);
        GroupVO base = toVo(group, userId, true);
        GroupDetailVO vo = new GroupDetailVO();
        org.springframework.beans.BeanUtils.copyProperties(base, vo);
        vo.setSessionId(group.getSessionId());
        vo.setOrderId(group.getOrderId());
        vo.setCancelReason(group.getCancelReason());
        vo.setFormedAt(group.getFormedAt());
        vo.setLockedAt(group.getLockedAt());

        List<GroupMember> members = groupMemberMapper.selectList(Wrappers.<GroupMember>lambdaQuery()
                .eq(GroupMember::getGroupId, id)
                .orderByAsc(GroupMember::getMemberRole, GroupMember::getJoinedAt));
        Map<Long, SysUser> users = members.isEmpty() ? Map.of()
                : sysUserMapper.selectBatchIds(members.stream().map(GroupMember::getUserId).distinct().toList())
                        .stream().collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));
        List<GroupMemberVO> memberVos = new ArrayList<>();
        for (GroupMember member : members) {
            // 已退出 / 已退款 / 退款中的成员不在成员列表展示
            if (member.getStatus() == GroupMemberStatus.QUIT || member.getStatus() == GroupMemberStatus.REFUNDED
                    || member.getStatus() == GroupMemberStatus.REFUNDING
                    || member.getStatus() == GroupMemberStatus.EXPIRED) {
                continue;
            }
            memberVos.add(toMemberVo(member, users));
            if (userId != null && userId.equals(member.getUserId())) {
                vo.setMyOrderId(member.getOrderId());
            }
        }
        vo.setMembers(memberVos);
        vo.setRefunding(refundSeatService.isRefunding(id, userId));
        fillRoomNames(List.of(vo));
        return vo;
    }

    // ==================== 报名 / 退出 ====================

    /**
     * 报名加入拼局。使用分布式锁（粒度=拼局）避免并发超额，数据库乐观锁兜底。
     */
    @Transactional(rollbackFor = Exception.class)
    public GroupDetailVO join(Long groupId, Long userId) {
        return distributedLock.executeWithLock("jbs:lock:group:" + groupId, 5, 15, () -> doJoin(groupId, userId));
    }

    private GroupDetailVO doJoin(Long groupId, Long userId) {
        ScriptGroup group = require(groupId);
        groupStateMachine.assertRecruiting(group.getStatus());
        if (group.getDeadlineAt() != null && group.getDeadlineAt().isBefore(LocalDateTime.now())) {
            throw new BizException(ErrorCode.GROUP_DEADLINE_PASSED);
        }
        if (group.getCurrentPlayers() >= group.getNeedPlayers()) {
            throw new BizException(ErrorCode.GROUP_FULL);
        }
        // 查该用户在此拼局的所有历史记录（uk_group_member(group_id,user_id,deleted) 唯一，最多一条）
        GroupMember existing = groupMemberMapper.selectOne(Wrappers.<GroupMember>lambdaQuery()
                .eq(GroupMember::getGroupId, groupId)
                .eq(GroupMember::getUserId, userId)
                .last("limit 1"));
        if (existing != null) {
            // 退款审核中（已让出名额）不允许再次加入该局，否则会让已付款的人重新占位
            if (existing.getStatus() == GroupMemberStatus.REFUNDING) {
                throw new BizException(ErrorCode.ORDER_STATUS_ILLEGAL, "退款申请审核中，暂不可再次加入该拼局");
            }
            if (existing.getStatus() != null && existing.getStatus().occupied()) {
                // 仍占用名额（待支付/已报名/已支付）→ 拒绝重复报名
                throw new BizException(ErrorCode.GROUP_ALREADY_JOINED);
            }
        }
        assertUserTimeFree(userId, group);

        GroupMember member;
        if (existing != null) {
            // 退款/超时/退出后重新加入：复用旧记录，避免撞 uk_group_member 唯一键
            member = existing;
            member.setStatus(GroupMemberStatus.RESERVED);
            member.setOrderId(null);
            member.setQuitAt(null);
            member.setJoinedAt(LocalDateTime.now());
            groupMemberMapper.updateById(member);
        } else {
            member = new GroupMember();
            member.setGroupId(groupId);
            member.setUserId(userId);
            member.setMemberRole(GroupMemberRole.MEMBER);
            member.setStatus(GroupMemberStatus.RESERVED);
            member.setSeats(1);
            member.setJoinedAt(LocalDateTime.now());
            groupMemberMapper.insert(member);
        }

        group.setCurrentPlayers(group.getCurrentPlayers() + 1);
        int rows = scriptGroupMapper.updateById(group);
        if (rows == 0) {
            // 乐观锁冲突：并发下名额已被抢走
            throw new BizException(ErrorCode.GROUP_FULL);
        }
        // 重新读取，避免乐观锁导致的脏值
        group = require(groupId);

        // 报名即下单：支付成功后才真正锁定名额
        orderService.createOrderForMember(group, scriptService.require(group.getScriptId()), member);

        SysUser joiner = sysUserMapper.selectById(userId);
        String joinerName = joiner == null || joiner.getNickname() == null ? "新玩家" : joiner.getNickname();
        // 成员变动通知全员：新玩家加入后，局内所有人都能看到当前进度
        notifyMembers(groupId, MessageType.GROUP_JOIN, "有新玩家加入拼局",
                joinerName + " 加入了《" + scriptService.require(group.getScriptId()).getName() + "》拼局，当前 "
                        + group.getCurrentPlayers() + "/" + group.getNeedPlayers() + " 人（已付 "
                        + nz(group.getPaidPlayers()) + " 人），待其完成支付后名额最终锁定。");

        if (group.getCurrentPlayers() >= group.getNeedPlayers()) {
            markFormed(group);
        }
        return detail(groupId, userId);
    }

    /** 满员：进入「等待全员支付」状态，不再生成订单（报名时已生成） */
    private void markFormed(ScriptGroup group) {
        if (group.getStatus() != GroupStatus.WAITING_FORMING) {
            return;
        }
        group.setStatus(groupStateMachine.fire(group.getStatus(), GroupEvent.FORM_FULL));
        group.setFormedAt(LocalDateTime.now());
        scriptGroupMapper.updateById(group);
        notifyMembers(group.getId(), MessageType.GROUP_FORMED, "拼局已满员",
                "拼局 " + group.getGroupNo() + " 已满员（" + nz(group.getPaidPlayers()) + "/"
                        + group.getNeedPlayers() + " 已支付）· " + sceneText(group)
                        + "。未支付的玩家请在 15 分钟内完成支付，超时名额将释放给其他人。");
    }

    @Transactional(rollbackFor = Exception.class)
    public void quit(Long groupId, Long userId) {
        distributedLock.executeWithLock("jbs:lock:group:" + groupId, 5, 15, () -> {
            ScriptGroup group = require(groupId);
            GroupMember member = groupMemberMapper.selectOne(Wrappers.<GroupMember>lambdaQuery()
                    .eq(GroupMember::getGroupId, groupId)
                    .eq(GroupMember::getUserId, userId)
                    .in(GroupMember::getStatus, GroupMemberStatus.RESERVED, GroupMemberStatus.JOINED, GroupMemberStatus.PAID)
                    .last("limit 1"));
            if (member == null) {
                throw new BizException(ErrorCode.GROUP_NOT_JOINED);
            }
            if (member.getMemberRole() == GroupMemberRole.LEADER) {
                throw new BizException(ErrorCode.GROUP_LEADER_CANNOT_QUIT);
            }
            // 已支付成员不能直接退出：应走退款申请流程（前端会引导到退款申请页）
            if (member.getStatus() == GroupMemberStatus.PAID) {
                throw new BizException(ErrorCode.ORDER_STATUS_ILLEGAL, "已支付的订单请通过「申请退款」退出");
            }
            int advanceHours = configService.getInt("group.lock.advance.hours", 2);
            if (group.getStartTime() != null
                    && LocalDateTime.now().isAfter(group.getStartTime().minusHours(advanceHours))) {
                throw new BizException(ErrorCode.GROUP_QUIT_FORBIDDEN, advanceHours);
            }
            // 先落成员状态与名额，再处理订单：订单事件回调会跳过已退出/已退款的成员，避免重复扣减
            boolean wasPaid = member.getStatus() == GroupMemberStatus.PAID;
            member.setStatus(GroupMemberStatus.QUIT);
            member.setQuitAt(LocalDateTime.now());
            groupMemberMapper.updateById(member);

            group.setCurrentPlayers(Math.max(nz(group.getCurrentPlayers()) - 1, 0));
            if (wasPaid) {
                group.setPaidPlayers(Math.max(nz(group.getPaidPlayers()) - 1, 0));
            }
            scriptGroupMapper.updateById(group);

            if (member.getOrderId() != null) {
                if (wasPaid) {
                    // 已支付：走退款（按开场时间窗计算违约金）
                    com.jubensha.store.order.dto.RefundDTO dto = new com.jubensha.store.order.dto.RefundDTO();
                    dto.setReason("退出拼局");
                    orderService.refund(member.getOrderId(), dto, userId, false);
                } else {
                    // 未支付：直接关闭订单
                    orderService.cancel(member.getOrderId(), "退出拼局", userId, false);
                }
            }
            // 退出通知全员（此时该成员状态已变 QUIT，不会被通知到）
            notifyMembers(groupId, MessageType.GROUP_MEMBER_DROP, "有玩家退出拼局",
                    "一位玩家退出了《" + scriptService.require(group.getScriptId()).getName() + "》拼局，名额已释放，当前 "
                            + group.getCurrentPlayers() + "/" + group.getNeedPlayers() + " 人。");
            return null;
        });
    }

    // ==================== 成团 / 锁局 / 取消 ====================

    /** 满员成团：生成场次 + 为每位成员生成待支付订单 */
    @Transactional(rollbackFor = Exception.class)
    public void formGroup(ScriptGroup group, Long operatorId) {
        Script script = scriptService.require(group.getScriptId());
        group = require(group.getId());
        if (group.getStatus() == GroupStatus.WAITING_FORMING) {
            group.setStatus(groupStateMachine.fire(group.getStatus(), GroupEvent.FORM_FULL));
            group.setFormedAt(LocalDateTime.now());
            scriptGroupMapper.updateById(group);
        }
        activateGroup(require(group.getId()), script, GroupEvent.CREATE_ORDER, operatorId);
    }

    /** 手动锁局（店长/店员） */
    @Transactional(rollbackFor = Exception.class)
    public GroupDetailVO lock(Long groupId, Long operatorId) {
        ScriptGroup group = require(groupId);
        if (group.getStatus() == GroupStatus.WAITING_FORMING) {
            group.setStatus(groupStateMachine.fire(group.getStatus(), GroupEvent.LOCK_MANUAL));
            group.setFormedAt(LocalDateTime.now());
        } else if (group.getStatus() == GroupStatus.FORMED) {
            group.setStatus(groupStateMachine.fire(group.getStatus(), GroupEvent.CREATE_ORDER));
        } else {
            throw new BizException(ErrorCode.GROUP_STATUS_ILLEGAL,
                    "拼局当前状态为「" + group.getStatus().getLabel() + "」，无法锁局");
        }
        group.setLockedAt(LocalDateTime.now());
        scriptGroupMapper.updateById(group);

        Script script = scriptService.require(group.getScriptId());
        activateGroup(require(groupId), script, null, operatorId);
        return detail(groupId, operatorId);
    }

    /** 未成团转整车预约：发起人包下剩余名额 */
    @Transactional(rollbackFor = Exception.class)
    public GroupDetailVO convertFullCar(Long groupId, Long operatorId) {
        ScriptGroup group = require(groupId);
        // 用户主动转整车时只允许发起人（operatorId=null 是定时任务自动转，跳过校验）
        if (operatorId != null && !Objects.equals(group.getInitiatorId(), operatorId)
                && !com.jubensha.store.common.security.SecurityUtils.isAdminOrManager()) {
            throw new BizException(ErrorCode.FORBIDDEN, "只有发起人或门店管理员可以转整车预约");
        }
        if (group.getStatus() != GroupStatus.WAITING_FORMING && group.getStatus() != GroupStatus.FORMED) {
            throw new BizException(ErrorCode.GROUP_STATUS_ILLEGAL,
                    "拼局当前状态为「" + group.getStatus().getLabel() + "」，无法转整车");
        }
        Script script = scriptService.require(group.getScriptId());
        int remaining = Math.max(group.getNeedPlayers() - group.getCurrentPlayers(), 0);
        group.setStatus(groupStateMachine.fire(group.getStatus(), GroupEvent.CONVERT_FULL_CAR));
        scriptGroupMapper.updateById(group);

        PlaySession session = ensureSession(group, script);
        createMemberOrders(group, script, session);
        if (remaining > 0) {
            createFullCarOrder(group, script, session, remaining);
        }
        messageService.send(group.getInitiatorId(), MessageType.GROUP_FORMED, "拼局已转整车预约",
                "拼局 " + group.getGroupNo() + " 未满员，已按规则转为整车预约，请完成支付。", groupId);
        return detail(groupId, operatorId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long groupId, String reason, Long operatorId, boolean admin) {
        ScriptGroup group = require(groupId);
        if (!admin && !Objects.equals(group.getInitiatorId(), operatorId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "只有发起人或门店管理员可以取消拼局");
        }
        if (group.getStatus().finished()) {
            throw new BizException(ErrorCode.GROUP_STATUS_ILLEGAL, "拼局已结束，无法取消");
        }
        GroupEvent event = group.getStatus() == GroupStatus.WAITING_FORMING && !admin
                ? GroupEvent.DISSOLVE : GroupEvent.CANCEL;
        group.setStatus(groupStateMachine.fire(group.getStatus(), event));
        group.setCancelledAt(LocalDateTime.now());
        group.setCancelReason(reason == null ? "发起人取消" : reason);
        scriptGroupMapper.updateById(group);

        // 关闭未支付订单
        orderMapper.selectList(Wrappers.<Order>lambdaQuery()
                        .eq(Order::getGroupId, groupId)
                        .eq(Order::getStatus, OrderStatus.PENDING_PAY))
                .forEach(order -> {
                    try {
                        orderService.cancel(order.getId(), "拼局已取消", order.getUserId(), true);
                    } catch (Exception e) {
                        log.warn("关闭拼局订单失败 orderNo={} err={}", order.getOrderNo(), e.getMessage());
                    }
                });
        notifyMembers(groupId, MessageType.GROUP_DISSOLVED, "拼局已取消",
                "拼局 " + group.getGroupNo() + " 已取消：" + group.getCancelReason());
    }

    /**
     * 定时回收：
     * ① 招募中（WAITING_FORMING / FORMED）过期未满 → 转整车或解散（已付全额退）；
     * ② PENDING_PAY 僵尸局（截止后仍未完成支付）→ 关单 + 解散。
     */
    @Transactional(rollbackFor = Exception.class)
    public int dissolveExpiredGroups() {
        // 列表接口与定时任务都会触发，加锁避免并发重复退款；拿不到锁说明已有实例在处理，本轮跳过
        try {
            return distributedLock.executeWithLock("jbs:lock:group:dissolve", 0, 180, this::doDissolveExpired);
        } catch (BizException e) {
            log.debug("拼局回收已被其他线程占用，跳过本轮");
            return 0;
        }
    }

    private int doDissolveExpired() {
        int count = 0;
        LocalDateTime now = LocalDateTime.now();
        List<ScriptGroup> recruitingExpired = scriptGroupMapper.selectList(Wrappers.<ScriptGroup>lambdaQuery()
                .in(ScriptGroup::getStatus, GroupStatus.WAITING_FORMING, GroupStatus.FORMED)
                .lt(ScriptGroup::getDeadlineAt, now)
                .last("limit 100"));
        for (ScriptGroup group : recruitingExpired) {
            try {
                boolean full = nz(group.getCurrentPlayers()) >= nz(group.getNeedPlayers());
                boolean autoFullCar = group.getAutoFullCar() != null && group.getAutoFullCar() == 1
                        && configService.getBoolean("group.auto.full.car", true);
                // 已满员却仍未锁定 = 有人始终不付款，不再转整车（没有剩余名额），直接解散退款
                if (autoFullCar && !full) {
                    convertFullCar(group.getId(), null);
                } else {
                    dissolveGroup(group, "到截止时间未成团，已自动解散");
                }
                count++;
            } catch (Exception e) {
                log.warn("处理超时拼局失败 groupNo={} err={}", group.getGroupNo(), e.getMessage());
            }
        }

        // 僵尸局：卡在待支付超过 2 小时（历史数据与异常路径兜底）
        List<ScriptGroup> zombies = scriptGroupMapper.selectList(Wrappers.<ScriptGroup>lambdaQuery()
                .eq(ScriptGroup::getStatus, GroupStatus.PENDING_PAY)
                .lt(ScriptGroup::getDeadlineAt, now.minusHours(2))
                .last("limit 50"));
        for (ScriptGroup group : zombies) {
            try {
                dissolveGroup(group, "拼局长时间未完成支付，已自动解散");
                count++;
            } catch (Exception e) {
                log.warn("回收僵尸拼局失败 groupNo={} err={}", group.getGroupNo(), e.getMessage());
            }
        }
        return count;
    }

    /**
     * 解散拼局：关闭未付订单 + 已付全额退款（拼局未成团不收违约金）+ 通知。
     */
    private void dissolveGroup(ScriptGroup group, String reason) {
        // 先落终态：后续关单/退款会触发订单事件，事件回调看到终态就不会再流转或重复解散
        ScriptGroup fresh = require(group.getId());
        if (fresh.getStatus().finished()) {
            return;
        }
        fresh.setStatus(groupStateMachine.fire(fresh.getStatus(), GroupEvent.DISSOLVE));
        fresh.setCancelReason(reason);
        fresh.setCancelledAt(LocalDateTime.now());
        scriptGroupMapper.updateById(fresh);

        // 通知必须在成员状态被改成 EXPIRED/REFUNDED 之前发，否则筛选不到收件人
        notifyMembers(fresh.getId(), MessageType.GROUP_DISSOLVED, "拼局已解散",
                "拼局 " + fresh.getGroupNo() + " " + reason + "。已支付的款项将全额原路退回。");

        List<Order> pending = orderMapper.selectList(Wrappers.<Order>lambdaQuery()
                .eq(Order::getGroupId, group.getId())
                .eq(Order::getStatus, OrderStatus.PENDING_PAY));
        for (Order order : pending) {
            try {
                orderService.cancel(order.getId(), reason, order.getUserId(), true);
            } catch (Exception e) {
                log.warn("解散拼局关单失败 orderNo={} err={}", order.getOrderNo(), e.getMessage());
            }
        }

        List<GroupMember> paidMembers = groupMemberMapper.selectList(Wrappers.<GroupMember>lambdaQuery()
                .eq(GroupMember::getGroupId, group.getId())
                .eq(GroupMember::getStatus, GroupMemberStatus.PAID));
        for (GroupMember member : paidMembers) {
            if (member.getOrderId() == null) {
                continue;
            }
            try {
                com.jubensha.store.order.dto.RefundDTO dto = new com.jubensha.store.order.dto.RefundDTO();
                dto.setReason(reason + "，全额退款");
                // chargePenalty=false：拼局没成，不能扣违约金
                orderService.refund(member.getOrderId(), dto, null, true, false);
            } catch (Exception e) {
                log.warn("拼局解散退款失败 groupId={} userId={} err={}", group.getId(), member.getUserId(), e.getMessage());
            }
        }

        log.info("拼局解散 groupNo={} 原因={}", fresh.getGroupNo(), reason);
    }

    // ==================== 可用时段 ====================

    /**
     * 计算某剧本某天可预约的时段。
     * 判定：时段未被其他拼局占用、房间有余量、开始时间晚于当前时间。
     */
    public List<SlotVO> slots(Long scriptId, LocalDate date) {
        Script script = scriptService.require(scriptId);
        List<TimeSlot> slots = sessionService.enabledSlots();
        List<Room> rooms = sessionService.enabledRooms();
        List<ScriptGroup> existing = scriptGroupMapper.selectList(Wrappers.<ScriptGroup>lambdaQuery()
                .eq(ScriptGroup::getScriptId, scriptId)
                .eq(ScriptGroup::getGroupDate, date)
                .in(ScriptGroup::getStatus, GroupStatus.WAITING_FORMING, GroupStatus.FORMED,
                        GroupStatus.PENDING_PAY, GroupStatus.LOCKED));

        List<SlotVO> result = new ArrayList<>();
        for (TimeSlot slot : slots) {
            LocalDateTime start = timeResolver.resolveStart(date, slot);
            LocalDateTime end = timeResolver.resolveEnd(start, script.getDurationMinutes());
            SlotVO vo = new SlotVO();
            vo.setTimeSlotId(slot.getId());
            vo.setCode(slot.getCode());
            vo.setName(slot.getName());
            vo.setStartTime(start);
            vo.setEndTime(end);
            vo.setAvailable(Boolean.TRUE);

            if (start.isBefore(LocalDateTime.now())) {
                vo.setAvailable(false);
                vo.setReason("该时段已开始，无法预约");
            }
            // 同剧本同时段占用的房间数达到房间总数则视为排满
            long occupied = existing.stream()
                    .filter(g -> Objects.equals(g.getTimeSlotId(), slot.getId()))
                    .count();
            if (occupied >= Math.max(rooms.size(), 1)) {
                vo.setAvailable(false);
                vo.setReason("该时段已排满，请选择其他时段");
            } else {
                vo.setRemainSeats((int) (Math.max(rooms.size(), 1) - occupied));
                existing.stream()
                        .filter(g -> Objects.equals(g.getTimeSlotId(), slot.getId()))
                        .findFirst()
                        .ifPresent(g -> vo.setOccupiedGroupId(g.getId()));
            }
            result.add(vo);
        }
        return result;
    }

    // ==================== 事件订阅 ====================

    /** 订单支付成功：成员转入已支付，满员且全员已付则锁定场次 */
    @EventListener
    @Transactional(rollbackFor = Exception.class)
    public void onOrderPaid(OrderPaidEvent event) {
        if (event.getGroupId() == null) {
            return;
        }
        ScriptGroup group = scriptGroupMapper.selectById(event.getGroupId());
        if (group == null) {
            return;
        }
        GroupMember member = groupMemberMapper.selectOne(Wrappers.<GroupMember>lambdaQuery()
                .eq(GroupMember::getGroupId, group.getId())
                .eq(GroupMember::getUserId, event.getUserId())
                .in(GroupMember::getStatus, GroupMemberStatus.RESERVED, GroupMemberStatus.JOINED,
                        GroupMemberStatus.PAID)
                .last("limit 1"));
        boolean firstPay = false;
        if (member != null) {
            firstPay = member.getStatus() != GroupMemberStatus.PAID;
            member.setStatus(GroupMemberStatus.PAID);
            member.setOrderId(event.getOrderId());
            groupMemberMapper.updateById(member);
        }
        // 重复回调不重复计数
        if (firstPay) {
            group.setPaidPlayers(Math.min(nz(group.getPaidPlayers()) + 1, nz(group.getNeedPlayers())));
            scriptGroupMapper.updateById(group);
        }
        group = require(group.getId());

        // 报名即付流程：满员（FORMED）且全员已付 → 直接锁场
        if (group.getStatus() == GroupStatus.FORMED && nz(group.getPaidPlayers()) >= nz(group.getNeedPlayers())) {
            lockFullyPaidGroup(group);
            return;
        }
        // 旧流程兼容：手动锁局/转整车后统一支付
        if (group.getStatus() != GroupStatus.PENDING_PAY) {
            return;
        }
        long total = orderMapper.selectCount(Wrappers.<Order>lambdaQuery()
                .eq(Order::getGroupId, group.getId())
                .ne(Order::getStatus, OrderStatus.CANCELLED));
        long paid = orderMapper.selectCount(Wrappers.<Order>lambdaQuery()
                .eq(Order::getGroupId, group.getId())
                .in(Order::getStatus, OrderStatus.PAID, OrderStatus.COMPLETED));
        if (total > 0 && paid >= total) {
            group.setStatus(groupStateMachine.fire(group.getStatus(), GroupEvent.PAY_SUCCESS));
            group.setLockedAt(LocalDateTime.now());
            scriptGroupMapper.updateById(group);
            notifyMembers(group.getId(), MessageType.GROUP_FORMED, "拼局已锁定",
                    "拼局 " + group.getGroupNo() + " 全员支付完成，场次已锁定，请准时到场！");
            log.info("拼局锁定 groupNo={}", group.getGroupNo());
        }
    }

    /** 全员已付：创建场次、回填订单场次、锁局并通知 */
    private void lockFullyPaidGroup(ScriptGroup group) {
        Script script = scriptService.require(group.getScriptId());
        PlaySession session = ensureSession(group, script);
        // 报名时订单已生成，此时补上 sessionId，结场才能按场次完成订单
        orderMapper.update(null, Wrappers.<Order>lambdaUpdate()
                .eq(Order::getGroupId, group.getId())
                .isNull(Order::getSessionId)
                .set(Order::getSessionId, session.getId()));
        group.setStatus(groupStateMachine.fire(group.getStatus(), GroupEvent.PAY_SUCCESS));
        group.setLockedAt(LocalDateTime.now());
        scriptGroupMapper.updateById(group);
        notifyMembers(group.getId(), MessageType.GROUP_FORMED, "拼局已成团，场次已锁定",
                "拼局 " + group.getGroupNo() + " 全员支付完成 · " + sceneText(group)
                        + "。入场码已在「我的订单」生成，到店出示即可。");
        log.info("拼局锁定 groupNo={} 已付 {}/{}", group.getGroupNo(), group.getPaidPlayers(), group.getNeedPlayers());
    }

    /**
     * 订单取消 / 退款：释放名额。
     * 支付超时 → 成员 EXPIRED 并归还名额；退款 → 成员 REFUNDED。
     * 满员后有人掉队时拼局退回招募状态。
     */
    @EventListener
    @Transactional(rollbackFor = Exception.class)
    public void onOrderCancelled(OrderCancelledEvent event) {
        if (event.getGroupId() == null) {
            return;
        }
        GroupMember member = groupMemberMapper.selectOne(Wrappers.<GroupMember>lambdaQuery()
                .eq(GroupMember::getGroupId, event.getGroupId())
                .eq(GroupMember::getUserId, event.getUserId())
                .last("limit 1"));
        // 退款申请已在申请阶段释放名额并把成员改为 REFUNDING，这里只转终态，避免重复扣减
        if (event.isRefund() && member != null && member.getStatus() == GroupMemberStatus.REFUNDING) {
            refundSeatService.finalizeOnRefund(event.getGroupId(), event.getUserId());
            // 发起人走退款申请流程退出时同样要转让（名额已在申请阶段让出，这里只移交身份）
            ScriptGroup groupForTransfer = scriptGroupMapper.selectById(event.getGroupId());
            if (groupForTransfer != null && !groupForTransfer.getStatus().finished()
                    && member.getMemberRole() == GroupMemberRole.LEADER) {
                transferLeaderOrDissolve(groupForTransfer, member);
            }
            return;
        }
        if (member == null || member.getStatus() == null || !member.getStatus().occupied()
                || (member.getOrderId() != null && event.getOrderId() != null
                && !member.getOrderId().equals(event.getOrderId()))) {
            return;
        }
        ScriptGroup group = scriptGroupMapper.selectById(event.getGroupId());
        if (group == null) {
            return;
        }
        boolean wasPaid = member.getStatus() == GroupMemberStatus.PAID;
        member.setStatus(event.isRefund() ? GroupMemberStatus.REFUNDED : GroupMemberStatus.EXPIRED);
        groupMemberMapper.updateById(member);

        group.setCurrentPlayers(Math.max(nz(group.getCurrentPlayers()) - 1, 0));
        if (wasPaid) {
            group.setPaidPlayers(Math.max(nz(group.getPaidPlayers()) - 1, 0));
        }
        scriptGroupMapper.updateById(group);

        if (group.getStatus() == GroupStatus.FORMED && nz(group.getCurrentPlayers()) < nz(group.getNeedPlayers())) {
            group.setStatus(groupStateMachine.fire(group.getStatus(), GroupEvent.MEMBER_DROP));
            group.setFormedAt(null);
            scriptGroupMapper.updateById(group);
            messageService.send(group.getInitiatorId(), MessageType.GROUP_MEMBER_DROP, "有玩家未完成支付",
                    "拼局 " + group.getGroupNo() + " 有成员未支付或已退出，名额已释放（"
                            + group.getCurrentPlayers() + "/" + group.getNeedPlayers()
                            + "），可继续招募。", group.getId());
        }

        // 发起人退出：优先转让给其他成员，无人接手才解散（已付的会全额退回）。
        // LOCKED（全员已付、场次已锁定）同样允许退出与转让——付款成员临时有事是正当需求；
        // 锁定局转让后不回招募（场次/DM 已排定），仅空座由门店现场处理。
        if (member.getMemberRole() == GroupMemberRole.LEADER
                && !group.getStatus().finished()) {
            transferLeaderOrDissolve(group, member);
        }
    }

    /**
     * 发起人退出时转让发起人身份：
     * 优先选已支付(PAID)且加入最早的成员，其次选仍在局中的最早加入成员；
     * 局里没有第二个人时才解散。转让后通知全员。
     */
    private void transferLeaderOrDissolve(ScriptGroup group, GroupMember outgoingLeader) {
        // 还在局里、能接手的成员（排除已退出的发起人自己）
        List<GroupMember> candidates = groupMemberMapper.selectList(Wrappers.<GroupMember>lambdaQuery()
                .eq(GroupMember::getGroupId, group.getId())
                .ne(GroupMember::getId, outgoingLeader.getId())
                .in(GroupMember::getStatus, GroupMemberStatus.RESERVED, GroupMemberStatus.JOINED,
                        GroupMemberStatus.PAID)
                .orderByAsc(GroupMember::getJoinedAt));
        if (candidates.isEmpty()) {
            dissolveGroup(group, "发起人退出后无人接手，拼局已解散");
            return;
        }
        // 最早支付的优先；都没有支付过就取最早加入的
        GroupMember successor = candidates.stream()
                .filter(m -> m.getStatus() == GroupMemberStatus.PAID)
                .findFirst()
                .orElse(candidates.get(0));
        // 旧发起人降级为普通成员，避免出现两个 LEADER（前端靠 memberRole 显示「发起人」标签）
        outgoingLeader.setMemberRole(GroupMemberRole.MEMBER);
        groupMemberMapper.updateById(outgoingLeader);
        successor.setMemberRole(GroupMemberRole.LEADER);
        groupMemberMapper.updateById(successor);
        group.setInitiatorId(successor.getUserId());
        scriptGroupMapper.updateById(group);

        SysUser newLeader = sysUserMapper.selectById(successor.getUserId());
        String newLeaderName = newLeader == null ? "新玩家" : newLeader.getNickname();
        notifyMembers(group.getId(), MessageType.GROUP_JOIN, "发起人已变更",
                "原发起人已退出拼局，" + newLeaderName + " 已接任发起人，拼局继续招募。");
        log.info("发起人转让 groupNo={} 新发起人 userId={}", group.getGroupNo(), successor.getUserId());
    }

    // ==================== 内部方法 ====================

    /** 激活拼局：生成场次 + 为每位成员生成待支付订单 */
    private void activateGroup(ScriptGroup group, Script script, GroupEvent extraEvent, Long operatorId) {
        PlaySession session = ensureSession(group, script);
        if (extraEvent != null && group.getStatus() == GroupStatus.FORMED) {
            group.setStatus(groupStateMachine.fire(group.getStatus(), extraEvent));
            scriptGroupMapper.updateById(group);
        }
        createMemberOrders(group, script, session);
    }

    private PlaySession ensureSession(ScriptGroup group, Script script) {
        PlaySession session = sessionService.createFromGroup(group, script);
        if (group.getSessionId() == null) {
            group.setSessionId(session.getId());
            scriptGroupMapper.updateById(group);
        }
        return session;
    }

    private void createMemberOrders(ScriptGroup group, Script script, PlaySession session) {
        List<GroupMember> members = groupMemberMapper.selectList(Wrappers.<GroupMember>lambdaQuery()
                .eq(GroupMember::getGroupId, group.getId())
                .in(GroupMember::getStatus, GroupMemberStatus.RESERVED, GroupMemberStatus.JOINED, GroupMemberStatus.PAID));
        orderService.createOrdersForGroup(group, script, members);
        if (group.getOrderId() == null) {
            GroupMember leader = members.stream()
                    .filter(m -> m.getMemberRole() == GroupMemberRole.LEADER).findFirst().orElse(null);
            if (leader != null && leader.getOrderId() != null) {
                group.setOrderId(leader.getOrderId());
                scriptGroupMapper.updateById(group);
            }
        }
    }

    /** 整车订单：发起人为剩余名额买单 */
    private void createFullCarOrder(ScriptGroup group, Script script, PlaySession session, int remaining) {
        com.jubensha.store.order.dto.OrderCreateDTO dto = new com.jubensha.store.order.dto.OrderCreateDTO();
        dto.setScriptId(group.getScriptId());
        dto.setGroupId(group.getId());
        dto.setSessionId(session.getId());
        dto.setOrderType(OrderType.FULL_CAR.getCode());
        dto.setPlayerCount(remaining);
        SysUser initiator = sysUserMapper.selectById(group.getInitiatorId());
        dto.setContactName(initiator == null ? "发起人" : initiator.getNickname());
        dto.setContactPhone(initiator == null ? "" : (initiator.getPhone() == null ? "" : initiator.getPhone()));
        dto.setRemark("拼局未满员转整车预约，包含剩余 " + remaining + " 个名额");
        // 剩余名额可能小于剧本最少人数（发起人只是替缺的人买单），跳过人数下限校验
        dto.setSkipPlayerCountCheck(true);
        orderService.create(dto, group.getInitiatorId());
        group.setOrderId(orderMapper.selectOne(Wrappers.<Order>lambdaQuery()
                .eq(Order::getGroupId, group.getId())
                .orderByDesc(Order::getId).last("limit 1")).getId());
        scriptGroupMapper.updateById(group);
    }

    private void assertUserTimeFree(Long userId, ScriptGroup group) {
        List<Long> myGroupIds = groupMemberMapper.selectList(Wrappers.<GroupMember>lambdaQuery()
                        .eq(GroupMember::getUserId, userId)
                        .in(GroupMember::getStatus, GroupMemberStatus.RESERVED, GroupMemberStatus.JOINED, GroupMemberStatus.PAID)).stream()
                .map(GroupMember::getGroupId).toList();
        if (myGroupIds.isEmpty()) {
            return;
        }
        List<ScriptGroup> conflicts = scriptGroupMapper.selectList(Wrappers.<ScriptGroup>lambdaQuery()
                .in(ScriptGroup::getId, myGroupIds)
                .in(ScriptGroup::getStatus, GroupStatus.WAITING_FORMING, GroupStatus.FORMED,
                        GroupStatus.PENDING_PAY, GroupStatus.LOCKED)
                .lt(ScriptGroup::getStartTime, group.getEndTime())
                .gt(ScriptGroup::getEndTime, group.getStartTime()));
        if (!conflicts.isEmpty()) {
            throw new BizException(ErrorCode.GROUP_SLOT_OCCUPIED,
                    "你在该时段已有拼局「" + conflicts.get(0).getGroupNo() + "」，请勿重复报名");
        }
    }

    private void checkSlotFree(Long scriptId, LocalDate date, Long timeSlotId, Long excludeGroupId) {
        long occupied = scriptGroupMapper.selectCount(Wrappers.<ScriptGroup>lambdaQuery()
                .eq(ScriptGroup::getScriptId, scriptId)
                .eq(ScriptGroup::getGroupDate, date)
                .eq(ScriptGroup::getTimeSlotId, timeSlotId)
                .ne(excludeGroupId != null, ScriptGroup::getId, excludeGroupId)
                .in(ScriptGroup::getStatus, GroupStatus.WAITING_FORMING, GroupStatus.FORMED,
                        GroupStatus.PENDING_PAY, GroupStatus.LOCKED));
        int roomCount = Math.max(sessionService.enabledRooms().size(), 1);
        if (occupied >= roomCount) {
            throw new BizException(ErrorCode.GROUP_SLOT_OCCUPIED);
        }
    }

    private void validatePlayers(Script script, Integer players) {
        if (players == null || script.getMinPlayers() == null || script.getMaxPlayers() == null) {
            throw new BizException(ErrorCode.GROUP_PLAYER_COUNT_ILLEGAL);
        }
        if (players < script.getMinPlayers() || players > script.getMaxPlayers()) {
            throw new BizException(ErrorCode.GROUP_PLAYER_COUNT_ILLEGAL,
                    "《" + script.getName() + "》人数范围为 " + script.getMinPlayers() + "-"
                            + script.getMaxPlayers() + " 人，当前填写 " + players + " 人");
        }
    }

    private int calcMinPlayers(int needPlayers) {
        BigDecimal rate = configService.getDecimal("group.min.players.rate", new BigDecimal("0.70"));
        int min = BigDecimal.valueOf(needPlayers).multiply(rate)
                .setScale(0, RoundingMode.CEILING).intValue();
        return Math.max(min, 1);
    }

    private LocalDateTime calcDeadline(LocalDateTime start) {
        int hours = configService.getInt("group.deadline.hours", 24);
        LocalDateTime deadline = LocalDateTime.now().plusHours(hours);
        // 截止时间不得晚于开局前 2 小时
        LocalDateTime latest = start.minusHours(configService.getInt("group.lock.advance.hours", 2));
        return deadline.isAfter(latest) ? latest : deadline;
    }

    private void notifyMembers(Long groupId, MessageType type, String title, String content) {
        groupMemberMapper.selectList(Wrappers.<GroupMember>lambdaQuery()
                        .eq(GroupMember::getGroupId, groupId)
                        .in(GroupMember::getStatus, GroupMemberStatus.RESERVED, GroupMemberStatus.JOINED, GroupMemberStatus.PAID))
                .forEach(member -> messageService.send(member.getUserId(), type, title, content, groupId));
    }

    /** 「12-03 14:00 · 迷雾剧场 3 号房」 */
    private String sceneText(ScriptGroup group) {
        String time = group.getStartTime() == null ? ""
                : group.getStartTime().format(java.time.format.DateTimeFormatter.ofPattern("MM-dd HH:mm"));
        String room = "";
        if (group.getRoomId() != null) {
            room = sessionService.enabledRooms().stream()
                    .filter(r -> r.getId().equals(group.getRoomId()))
                    .map(Room::getName).findFirst().orElse("");
        }
        return room.isEmpty() ? time + " · 房间待门店安排" : time + " · " + room;
    }

    /** null 安全的整数取值 */
    private static int nz(Integer value) {
        return value == null ? 0 : value;
    }

    public ScriptGroup require(Long id) {
        ScriptGroup group = scriptGroupMapper.selectById(id);
        if (group == null) {
            throw new BizException(ErrorCode.GROUP_NOT_FOUND);
        }
        return group;
    }

    private GroupVO toVo(ScriptGroup group, Long userId, boolean withOwner) {
        GroupVO vo = new GroupVO();
        vo.setId(group.getId());
        vo.setGroupNo(group.getGroupNo());
        vo.setScriptId(group.getScriptId());
        vo.setInitiatorId(group.getInitiatorId());
        vo.setGroupDate(group.getGroupDate());
        vo.setTimeSlotId(group.getTimeSlotId());
        vo.setStartTime(group.getStartTime());
        vo.setEndTime(group.getEndTime());
        vo.setRoomId(group.getRoomId());
        vo.setNeedPlayers(group.getNeedPlayers());
        vo.setMinPlayers(group.getMinPlayers());
        vo.setCurrentPlayers(group.getCurrentPlayers());
        vo.setPaidPlayers(group.getPaidPlayers() == null ? 0 : group.getPaidPlayers());
        vo.setPricePerPerson(group.getPricePerPerson());
        vo.setStatus(group.getStatus() == null ? null : group.getStatus().getCode());
        vo.setStatusLabel(group.getStatus() == null ? null : group.getStatus().getLabel());
        vo.setDeadlineAt(group.getDeadlineAt());
        vo.setRemark(group.getRemark());
        if (group.getDeadlineAt() != null) {
            vo.setRemainSeconds(Math.max(Duration.between(LocalDateTime.now(), group.getDeadlineAt()).getSeconds(), 0));
        }
        Script script = scriptService.require(group.getScriptId());
        vo.setScriptName(script.getName());
        vo.setScriptCover(script.getCover());
        vo.setCategory(script.getCategory() == null ? null : script.getCategory().getCode());
        vo.setCategoryLabel(script.getCategory() == null ? null : script.getCategory().getLabel());
        vo.setDifficulty(script.getDifficulty());
        vo.setDurationMinutes(script.getDurationMinutes());
        SysUser initiator = sysUserMapper.selectById(group.getInitiatorId());
        if (initiator != null) {
            vo.setInitiatorNickname(initiator.getNickname());
            vo.setInitiatorAvatar(initiator.getAvatar());
        }
        try {
            TimeSlot slot = timeResolver.requireSlot(group.getTimeSlotId());
            vo.setTimeSlotName(slot.getName());
        } catch (Exception ignored) {
            // 时段被停用时不影响列表展示
        }
        if (userId != null) {
            var joined = groupMemberMapper.selectCount(Wrappers.<GroupMember>lambdaQuery()
                    .eq(GroupMember::getGroupId, group.getId())
                    .eq(GroupMember::getUserId, userId)
                    .in(GroupMember::getStatus, GroupMemberStatus.RESERVED, GroupMemberStatus.JOINED, GroupMemberStatus.PAID));
            vo.setJoined(joined != null && joined > 0);
            vo.setOwner(userId.equals(group.getInitiatorId()));
        } else {
            vo.setJoined(false);
            vo.setOwner(false);
        }
        return vo;
    }
}
