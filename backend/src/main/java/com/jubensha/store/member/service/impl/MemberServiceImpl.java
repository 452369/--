package com.jubensha.store.member.service.impl;

import com.jubensha.store.member.service.MemberService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.common.result.PageQuery;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.common.security.LoginUser;
import com.jubensha.store.common.security.SecurityUtils;
import com.jubensha.store.common.util.IdGenerator;
import com.jubensha.store.common.util.MoneyUtils;
import com.jubensha.store.member.dto.MemberQueryDTO;
import com.jubensha.store.member.dto.PointsAdjustDTO;
import com.jubensha.store.member.dto.RechargeDTO;
import com.jubensha.store.member.entity.BalanceFlow;
import com.jubensha.store.member.entity.Member;
import com.jubensha.store.member.entity.MemberLevel;
import com.jubensha.store.member.entity.PointsFlow;
import com.jubensha.store.member.entity.RechargeRule;
import com.jubensha.store.member.enums.BalanceFlowType;
import com.jubensha.store.member.enums.PointsFlowType;
import com.jubensha.store.member.mapper.BalanceFlowMapper;
import com.jubensha.store.member.mapper.MemberLevelMapper;
import com.jubensha.store.member.mapper.MemberMapper;
import com.jubensha.store.member.mapper.PointsFlowMapper;
import com.jubensha.store.member.mapper.RechargeRuleMapper;
import com.jubensha.store.member.vo.BalanceFlowVO;
import com.jubensha.store.member.vo.MemberDetailVO;
import com.jubensha.store.member.vo.MemberVO;
import com.jubensha.store.member.vo.PointsFlowVO;
import com.jubensha.store.system.service.SystemConfigService;
import com.jubensha.store.user.entity.SysUser;
import com.jubensha.store.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 会员服务。
 *
 * <p><b>核心约束：余额与积分只能通过本类的 {@code increase/decrease} 方法变更，
 * 每次变更都必须写入流水（before/after 快照），禁止任何地方直接 set 后 update。</b></p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {

    private final MemberMapper memberMapper;
    private final MemberLevelMapper memberLevelMapper;
    private final BalanceFlowMapper balanceFlowMapper;
    private final PointsFlowMapper pointsFlowMapper;
    private final RechargeRuleMapper rechargeRuleMapper;
    private final SysUserMapper sysUserMapper;
    private final SystemConfigService configService;

    // ==================== 查询 ====================

    public PageResult<MemberVO> page(MemberQueryDTO query) {
        LambdaQueryWrapper<Member> wrapper = Wrappers.<Member>lambdaQuery()
                .eq(query.getLevelId() != null, Member::getLevelId, query.getLevelId())
                .eq(query.getStatus() != null, Member::getStatus, query.getStatus());
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            String kw = query.getKeyword();
            List<Long> userIds = sysUserMapper.selectList(Wrappers.<SysUser>lambdaQuery()
                            .like(SysUser::getNickname, kw).or().like(SysUser::getPhone, kw)).stream()
                    .map(SysUser::getId).toList();
            wrapper.and(w -> {
                w.like(Member::getMemberNo, kw);
                if (!userIds.isEmpty()) {
                    w.or().in(Member::getUserId, userIds);
                }
            });
        }
        wrapper.orderByDesc(Member::getId);
        Page<Member> page = memberMapper.selectPage(query.toPage(Member.class, "id"), wrapper);
        Map<Long, MemberLevel> levels = levelMap();
        Map<Long, SysUser> users = userMap(page.getRecords().stream().map(Member::getUserId).toList());
        return PageResult.of(page, member -> toVo(member, levels, users));
    }

    public MemberDetailVO get(Long memberId) {
        Member member = requireMember(memberId);
        Map<Long, MemberLevel> levels = levelMap();
        Map<Long, SysUser> users = userMap(List.of(member.getUserId()));
        MemberVO base = toVo(member, levels, users);
        MemberDetailVO vo = new MemberDetailVO();
        org.springframework.beans.BeanUtils.copyProperties(base, vo);

        vo.setRecentBalanceFlows(balanceFlowMapper.selectList(Wrappers.<BalanceFlow>lambdaQuery()
                        .eq(BalanceFlow::getMemberId, memberId).orderByDesc(BalanceFlow::getId).last("limit 10"))
                .stream().map(this::toFlowVo).toList());
        vo.setRecentPointsFlows(pointsFlowMapper.selectList(Wrappers.<PointsFlow>lambdaQuery()
                        .eq(PointsFlow::getMemberId, memberId).orderByDesc(PointsFlow::getId).last("limit 10"))
                .stream().map(this::toPointsVo).toList());
        MemberLevel next = nextLevel(member.getLevelId());
        if (next != null) {
            vo.setNextLevelAmount(MoneyUtils.notNegative(
                    MoneyUtils.subtract(next.getUpgradeAmount(), member.getTotalConsume())));
        }
        return vo;
    }

    public MemberVO me(Long userId) {
        Member member = findByUserId(userId);
        if (member == null) {
            throw new BizException(ErrorCode.MEMBER_NOT_FOUND);
        }
        return toVo(member, levelMap(), userMap(List.of(userId)));
    }

    /**
     * 会员资产可读性校验：管理端（拥有 member:view）可查任意会员，玩家端仅限本人。
     *
     * <p>此前的流水接口直接用 {@code @PreAuthorize("hasAuthority('member:view')")} 拦截，
     * 导致玩家端查看「我的积分 / 我的余额」时被判定为越权（40300），页面表现为加载失败。</p>
     */
    public void assertReadable(Long memberId) {
        LoginUser loginUser = SecurityUtils.getLoginUserOptional().orElse(null);
        if (loginUser == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        if (loginUser.getPermissions() != null && loginUser.getPermissions().contains("member:view")) {
            return;
        }
        Member member = memberId == null || memberId <= 0 ? null : memberMapper.selectById(memberId);
        if (member == null) {
            // memberId 无效（前端尚未取到会员 ID）时返回空列表，不抛出越权异常，
            // 否则玩家端首帧会闪一次「加载失败」
            if (memberId == null || memberId <= 0) {
                return;
            }
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        SecurityUtils.assertSelfOrAdmin(member.getUserId());
    }

    public PageResult<BalanceFlowVO> balanceFlows(Long memberId, PageQuery query) {
        Page<BalanceFlow> page = balanceFlowMapper.selectPage(query.toPage(BalanceFlow.class, "id"),
                Wrappers.<BalanceFlow>lambdaQuery().eq(BalanceFlow::getMemberId, memberId)
                        .orderByDesc(BalanceFlow::getId));
        return PageResult.of(page, this::toFlowVo);
    }

    public PageResult<PointsFlowVO> pointsFlows(Long memberId, PageQuery query) {
        Page<PointsFlow> page = pointsFlowMapper.selectPage(query.toPage(PointsFlow.class, "id"),
                Wrappers.<PointsFlow>lambdaQuery().eq(PointsFlow::getMemberId, memberId)
                        .orderByDesc(PointsFlow::getId));
        return PageResult.of(page, this::toPointsVo);
    }

    // ==================== 会员生命周期 ====================

    /** 注册时开通会员，默认普通等级 */
    @Transactional(rollbackFor = Exception.class)
    public Member createForUser(Long userId, String nickname) {
        Member exists = findByUserId(userId);
        if (exists != null) {
            return exists;
        }
        MemberLevel defaultLevel = memberLevelMapper.selectOne(Wrappers.<MemberLevel>lambdaQuery()
                .orderByAsc(MemberLevel::getLevelOrder).last("limit 1"));
        Member member = new Member();
        member.setUserId(userId);
        member.setMemberNo(IdGenerator.next(IdGenerator.MEMBER));
        member.setLevelId(defaultLevel == null ? 1L : defaultLevel.getId());
        member.setBalance(MoneyUtils.ZERO);
        member.setGiftBalance(MoneyUtils.ZERO);
        member.setPoints(0);
        member.setTotalRecharge(MoneyUtils.ZERO);
        member.setTotalConsume(MoneyUtils.ZERO);
        member.setTotalSessions(0);
        member.setStatus(1);
        member.setJoinAt(LocalDateTime.now());
        memberMapper.insert(member);
        log.info("开通会员 userId={} memberNo={}", userId, member.getMemberNo());
        return member;
    }

    /**
     * 玩家自助储值：按当前登录用户定位会员后复用统一储值逻辑。
     *
     * <p>此前玩家端直接调 {@code POST /members/{id}/recharge}，该接口要求 member:recharge 权限，
     * 玩家必然 403；自助储值走本方法，结构上只允许给自己储值。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public BalanceFlowVO rechargeByUser(Long userId, RechargeDTO dto) {
        Member member = findByUserId(userId);
        if (member == null) {
            throw new BizException(ErrorCode.MEMBER_NOT_FOUND);
        }
        if (member.getStatus() != null && member.getStatus() == 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "会员已被停用，请联系门店");
        }
        return recharge(member.getId(), dto, userId);
    }

    /** 储值（按规则赠额），同时写流水 */
    @Transactional(rollbackFor = Exception.class)
    public BalanceFlowVO recharge(Long memberId, RechargeDTO dto, Long operatorId) {
        Member member = requireMember(memberId);
        BigDecimal rechargeAmount;
        BigDecimal giftAmount = MoneyUtils.ZERO;
        Integer giftPoints = 0;
        String remark = dto.getRemark();

        if (dto.getRuleId() != null) {
            RechargeRule rule = rechargeRuleMapper.selectById(dto.getRuleId());
            if (rule == null || (rule.getStatus() != null && rule.getStatus() == 0)) {
                throw new BizException(ErrorCode.RECHARGE_RULE_NOT_FOUND);
            }
            rechargeAmount = rule.getRechargeAmount();
            giftAmount = MoneyUtils.nullToZero(rule.getGiftAmount());
            giftPoints = rule.getGiftPoints() == null ? 0 : rule.getGiftPoints();
            remark = remark == null ? rule.getName() : remark;
        } else {
            if (dto.getAmount() == null || dto.getAmount().signum() <= 0) {
                throw new BizException(ErrorCode.PARAM_ERROR, "储值金额必须大于 0");
            }
            rechargeAmount = MoneyUtils.scale(dto.getAmount());
            // 未指定规则时，按金额匹配最接近的储值规则自动赠额
            RechargeRule matched = matchRule(rechargeAmount);
            if (matched != null) {
                giftAmount = MoneyUtils.nullToZero(matched.getGiftAmount());
                giftPoints = matched.getGiftPoints() == null ? 0 : matched.getGiftPoints();
                remark = remark == null ? ("自动匹配规则：" + matched.getName()) : remark;
            }
        }

        BalanceFlow flow = increase(member.getId(), rechargeAmount, giftAmount,
                BalanceFlowType.RECHARGE, "RECHARGE", null, remark, operatorId);
        // 使用条件累加，避免旧实体 version 冲突导致累计充值额静默丢失
        var rechargeUw = Wrappers.<Member>lambdaUpdate()
                .setSql("total_recharge = COALESCE(total_recharge, 0) + {0}", rechargeAmount)
                .eq(Member::getId, member.getId());
        memberMapper.update(null, rechargeUw);
        if (giftPoints > 0) {
            changePoints(member.getId(), PointsFlowType.EARN, giftPoints, "RECHARGE", null,
                    "储值赠送积分", operatorId);
        }
        upgradeIfNeeded(member.getId());
        return toFlowVo(flow);
    }

    @Transactional(rollbackFor = Exception.class)
    public void adjustPoints(Long memberId, PointsAdjustDTO dto, Long operatorId) {
        requireMember(memberId);
        PointsFlowType type = switch (dto.getType() == null ? "ADJUST" : dto.getType().toUpperCase()) {
            case "EARN" -> PointsFlowType.EARN;
            case "USE" -> PointsFlowType.USE;
            case "EXPIRE" -> PointsFlowType.EXPIRE;
            default -> PointsFlowType.ADJUST;
        };
        changePoints(memberId, type, dto.getPoints(), "MANUAL", null, dto.getRemark(), operatorId);
    }

    // ==================== 余额/积分原子操作（唯一入口） ====================

    /** 余额增加（充值/退赠） */
    @Transactional(rollbackFor = Exception.class)
    public BalanceFlow increase(Long memberId, BigDecimal principal, BigDecimal gift, BalanceFlowType type,
                                String bizType, Long bizId, String remark, Long operatorId) {
        Member snapshot = requireMember(memberId);
        BigDecimal before = MoneyUtils.nullToZero(snapshot.getBalance());
        var uw = Wrappers.<Member>lambdaUpdate()
                .setSql("balance = COALESCE(balance, 0) + {0}", principal)
                .setSql("gift_balance = COALESCE(gift_balance, 0) + {0}", gift)
                .eq(Member::getId, memberId);
        if (memberMapper.update(null, uw) == 0) {
            throw new BizException(ErrorCode.MEMBER_NOT_FOUND);
        }
        Member updated = requireMember(memberId);
        return writeBalanceFlow(memberId, type, MoneyUtils.scale(principal), MoneyUtils.scale(gift),
                before, MoneyUtils.nullToZero(updated.getBalance()), bizType, bizId, remark, operatorId);
    }

    /**
     * 余额扣减：优先扣赠送金（不可退），不足部分扣本金。
     */
    @Transactional(rollbackFor = Exception.class)
    public BalanceFlow decrease(Long memberId, BigDecimal amount, BalanceFlowType type,
                                String bizType, Long bizId, String remark, Long operatorId) {
        Member snapshot = requireMember(memberId);
        BigDecimal deduct = MoneyUtils.scale(amount);
        BigDecimal gift = MoneyUtils.nullToZero(snapshot.getGiftBalance());
        BigDecimal principal = MoneyUtils.nullToZero(snapshot.getBalance());
        if (MoneyUtils.add(gift, principal).compareTo(deduct) < 0) {
            throw new BizException(ErrorCode.MEMBER_BALANCE_NOT_ENOUGH);
        }
        BigDecimal giftUsed = MoneyUtils.min(gift, deduct);
        BigDecimal principalUsed = MoneyUtils.subtract(deduct, giftUsed);
        var uw = Wrappers.<Member>lambdaUpdate()
                .setSql("gift_balance = GREATEST(COALESCE(gift_balance, 0) - {0}, 0)", giftUsed)
                .setSql("balance = COALESCE(balance, 0) - {0}", principalUsed)
                .eq(Member::getId, memberId)
                .apply("(COALESCE(balance, 0) + COALESCE(gift_balance, 0)) >= {0}", deduct);
        if (memberMapper.update(null, uw) == 0) {
            throw new BizException(ErrorCode.MEMBER_BALANCE_NOT_ENOUGH);
        }
        Member updated = requireMember(memberId);
        return writeBalanceFlow(memberId, type, principalUsed.negate(), giftUsed.negate(),
                principal, MoneyUtils.nullToZero(updated.getBalance()), bizType, bizId, remark, operatorId);
    }

    /** 积分变更（唯一入口） */
    @Transactional(rollbackFor = Exception.class)
    public PointsFlow changePoints(Long memberId, PointsFlowType type, int points,
                                   String bizType, Long bizId, String remark, Long operatorId) {
        Member snapshot = requireMember(memberId);
        int before = snapshot.getPoints() == null ? 0 : snapshot.getPoints();
        var uw = Wrappers.<Member>lambdaUpdate()
                .setSql("points = COALESCE(points, 0) + {0}", points)
                .eq(Member::getId, memberId);
        if (points < 0) {
            uw.ge(Member::getPoints, -points);
        }
        if (memberMapper.update(null, uw) == 0) {
            throw new BizException(ErrorCode.MEMBER_POINTS_NOT_ENOUGH);
        }
        Member updated = requireMember(memberId);
        int after = updated.getPoints() == null ? 0 : updated.getPoints();

        PointsFlow flow = new PointsFlow();
        flow.setMemberId(memberId);
        flow.setFlowNo(IdGenerator.flow(IdGenerator.POINTS_FLOW));
        flow.setFlowType(type);
        flow.setPoints(points);
        flow.setBeforePoints(before);
        flow.setAfterPoints(after);
        flow.setBizType(bizType);
        flow.setBizId(bizId);
        flow.setRemark(remark);
        flow.setOperatorId(operatorId);
        pointsFlowMapper.insert(flow);
        return flow;
    }

    /** 消费成功后累计消费额与场次，并尝试升级 */
    @Transactional(rollbackFor = Exception.class)
    public void accumulateConsume(Long memberId, BigDecimal amount) {
        if (memberId == null) {
            return;
        }
        Member member = memberMapper.selectById(memberId);
        if (member == null) {
            return;
        }
        member.setTotalConsume(MoneyUtils.add(member.getTotalConsume(), amount));
        member.setTotalSessions((member.getTotalSessions() == null ? 0 : member.getTotalSessions()) + 1);
        memberMapper.updateById(member);
        upgradeIfNeeded(memberId);
    }

    /** 整单退款时回退累计消费与到店场次，回退后重新校验等级 */
    @Transactional(rollbackFor = Exception.class)
    public void deductConsume(Long memberId, BigDecimal amount) {
        if (memberId == null) {
            return;
        }
        Member member = memberMapper.selectById(memberId);
        if (member == null) {
            return;
        }
        // 下限保护：不为负（历史数据或多次部分退场景）
        BigDecimal consume = MoneyUtils.nullToZero(member.getTotalConsume());
        member.setTotalConsume(MoneyUtils.subtract(consume, amount).max(BigDecimal.ZERO));
        member.setTotalSessions(Math.max((member.getTotalSessions() == null ? 0 : member.getTotalSessions()) - 1, 0));
        memberMapper.updateById(member);
        upgradeIfNeeded(memberId);
    }

    /** 根据累计消费自动升级会员等级（口径可通过配置切换为累计充值） */
    @Transactional(rollbackFor = Exception.class)
    public void upgradeIfNeeded(Long memberId) {
        Member member = memberMapper.selectById(memberId);
        if (member == null) {
            return;
        }
        String mode = configService.getString("member.level.upgrade.mode", "CONSUME");
        BigDecimal base = "RECHARGE".equalsIgnoreCase(mode)
                ? MoneyUtils.nullToZero(member.getTotalRecharge())
                : MoneyUtils.nullToZero(member.getTotalConsume());
        List<MemberLevel> levels = memberLevelMapper.selectList(Wrappers.<MemberLevel>lambdaQuery()
                .orderByDesc(MemberLevel::getUpgradeAmount));
        for (MemberLevel level : levels) {
            if (base.compareTo(MoneyUtils.nullToZero(level.getUpgradeAmount())) >= 0) {
                if (!level.getId().equals(member.getLevelId())) {
                    member.setLevelId(level.getId());
                    memberMapper.updateById(member);
                    log.info("会员等级升级 memberId={} -> {}", memberId, level.getName());
                }
                return;
            }
        }
    }

    // ==================== 工具 ====================

    public Member findByUserId(Long userId) {
        return memberMapper.selectOne(Wrappers.<Member>lambdaQuery()
                .eq(Member::getUserId, userId).last("limit 1"));
    }

    public Member requireMember(Long memberId) {
        Member member = memberMapper.selectById(memberId);
        if (member == null) {
            throw new BizException(ErrorCode.MEMBER_NOT_FOUND);
        }
        return member;
    }

    private RechargeRule matchRule(BigDecimal amount) {
        LocalDateTime now = LocalDateTime.now();
        List<RechargeRule> rules = rechargeRuleMapper.selectList(Wrappers.<RechargeRule>lambdaQuery()
                .eq(RechargeRule::getStatus, 1).orderByAsc(RechargeRule::getRechargeAmount));
        RechargeRule matched = null;
        for (RechargeRule rule : rules) {
            if (rule.getStartAt() != null && rule.getStartAt().isAfter(now)) {
                continue;
            }
            if (rule.getEndAt() != null && rule.getEndAt().isBefore(now)) {
                continue;
            }
            if (amount.compareTo(rule.getRechargeAmount()) >= 0) {
                matched = rule;
            }
        }
        return matched;
    }

    private MemberLevel nextLevel(Long currentLevelId) {
        List<MemberLevel> levels = memberLevelMapper.selectList(Wrappers.<MemberLevel>lambdaQuery()
                .orderByAsc(MemberLevel::getUpgradeAmount));
        for (MemberLevel level : levels) {
            if (!level.getId().equals(currentLevelId)) {
                return level;
            }
        }
        return null;
    }

    private BalanceFlow writeBalanceFlow(Long memberId, BalanceFlowType type, BigDecimal amount, BigDecimal giftAmount,
                                         BigDecimal before, BigDecimal after, String bizType, Long bizId,
                                         String remark, Long operatorId) {
        BalanceFlow flow = new BalanceFlow();
        flow.setMemberId(memberId);
        flow.setFlowNo(IdGenerator.flow(IdGenerator.BALANCE_FLOW));
        flow.setFlowType(type);
        flow.setAmount(amount);
        flow.setGiftAmount(giftAmount);
        flow.setBeforeBalance(before);
        flow.setAfterBalance(after);
        flow.setBizType(bizType);
        flow.setBizId(bizId);
        flow.setRemark(remark);
        flow.setOperatorId(operatorId);
        balanceFlowMapper.insert(flow);
        return flow;
    }

    private Map<Long, MemberLevel> levelMap() {
        return memberLevelMapper.selectList(null).stream()
                .collect(Collectors.toMap(MemberLevel::getId, Function.identity(), (a, b) -> a));
    }

    private Map<Long, SysUser> userMap(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        return sysUserMapper.selectBatchIds(userIds.stream().distinct().toList()).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));
    }

    private MemberVO toVo(Member member, Map<Long, MemberLevel> levels, Map<Long, SysUser> users) {
        MemberVO vo = new MemberVO();
        vo.setId(member.getId());
        vo.setUserId(member.getUserId());
        vo.setMemberNo(member.getMemberNo());
        vo.setLevelId(member.getLevelId());
        vo.setBalance(member.getBalance());
        vo.setGiftBalance(member.getGiftBalance());
        vo.setPoints(member.getPoints());
        vo.setTotalRecharge(member.getTotalRecharge());
        vo.setTotalConsume(member.getTotalConsume());
        vo.setTotalSessions(member.getTotalSessions());
        vo.setStatus(member.getStatus());
        vo.setJoinAt(member.getJoinAt());
        MemberLevel level = levels.get(member.getLevelId());
        if (level != null) {
            vo.setLevelName(level.getName());
            vo.setLevelCode(level.getCode());
            vo.setDiscountRate(level.getDiscountRate());
        }
        SysUser user = users.get(member.getUserId());
        if (user != null) {
            vo.setNickname(user.getNickname());
            vo.setAvatar(user.getAvatar());
            vo.setPhone(user.getPhone());
        }
        return vo;
    }

    private BalanceFlowVO toFlowVo(BalanceFlow flow) {
        BalanceFlowVO vo = new BalanceFlowVO();
        vo.setId(flow.getId());
        vo.setFlowNo(flow.getFlowNo());
        vo.setFlowType(flow.getFlowType() == null ? null : flow.getFlowType().getCode());
        vo.setFlowTypeLabel(flow.getFlowType() == null ? null : flow.getFlowType().getLabel());
        vo.setAmount(flow.getAmount());
        vo.setGiftAmount(flow.getGiftAmount());
        vo.setBeforeBalance(flow.getBeforeBalance());
        vo.setAfterBalance(flow.getAfterBalance());
        vo.setBizType(flow.getBizType());
        vo.setBizId(flow.getBizId());
        vo.setRemark(flow.getRemark());
        vo.setCreatedAt(flow.getCreatedAt());
        return vo;
    }

    private PointsFlowVO toPointsVo(PointsFlow flow) {
        PointsFlowVO vo = new PointsFlowVO();
        vo.setId(flow.getId());
        vo.setFlowNo(flow.getFlowNo());
        vo.setFlowType(flow.getFlowType() == null ? null : flow.getFlowType().getCode());
        vo.setFlowTypeLabel(flow.getFlowType() == null ? null : flow.getFlowType().getLabel());
        vo.setPoints(flow.getPoints());
        vo.setBeforePoints(flow.getBeforePoints());
        vo.setAfterPoints(flow.getAfterPoints());
        vo.setBizType(flow.getBizType());
        vo.setBizId(flow.getBizId());
        vo.setRemark(flow.getRemark());
        vo.setCreatedAt(flow.getCreatedAt());
        return vo;
    }
}
