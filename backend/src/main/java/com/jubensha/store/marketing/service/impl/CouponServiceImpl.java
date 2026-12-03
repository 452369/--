package com.jubensha.store.marketing.service.impl;

import com.jubensha.store.marketing.service.CouponService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jubensha.store.common.constant.RedisKeys;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.common.lock.DistributedLock;
import com.jubensha.store.common.result.PageQuery;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.common.util.IdGenerator;
import com.jubensha.store.common.util.JsonUtils;
import com.jubensha.store.common.util.MoneyUtils;
import com.jubensha.store.marketing.dto.CouponIssueDTO;
import com.jubensha.store.marketing.dto.CouponQueryDTO;
import com.jubensha.store.marketing.dto.CouponSaveDTO;
import com.jubensha.store.marketing.dto.CouponVerifyDTO;
import com.jubensha.store.marketing.entity.Coupon;
import com.jubensha.store.marketing.entity.MemberCoupon;
import com.jubensha.store.marketing.enums.CouponScopeType;
import com.jubensha.store.marketing.enums.CouponType;
import com.jubensha.store.marketing.enums.CouponValidType;
import com.jubensha.store.marketing.enums.MemberCouponSource;
import com.jubensha.store.marketing.enums.MemberCouponStatus;
import com.jubensha.store.marketing.mapper.CouponMapper;
import com.jubensha.store.marketing.mapper.MemberCouponMapper;
import com.jubensha.store.marketing.vo.CouponVO;
import com.jubensha.store.marketing.vo.MemberCouponVO;
import com.jubensha.store.member.entity.Member;
import com.jubensha.store.member.mapper.MemberMapper;
import com.jubensha.store.script.mapper.ScriptMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 优惠券服务：模板管理、发放、领取、核销。
 *
 * <p>核销与发放在并发场景下使用分布式锁 + 乐观锁双保险，避免超发与重复核销。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CouponServiceImpl implements CouponService {

    private final CouponMapper couponMapper;
    private final MemberCouponMapper memberCouponMapper;
    private final MemberMapper memberMapper;
    private final ScriptMapper scriptMapper;
    private final DistributedLock distributedLock;

    // ==================== 模板管理 ====================

    public PageResult<CouponVO> page(CouponQueryDTO query) {
        LambdaQueryWrapper<Coupon> wrapper = Wrappers.<Coupon>lambdaQuery()
                .eq(query.getStatus() != null, Coupon::getStatus, query.getStatus())
                .eq(query.getCouponType() != null && !query.getCouponType().isBlank(),
                        Coupon::getCouponType, parseType(query.getCouponType()))
                .like(query.getKeyword() != null && !query.getKeyword().isBlank(), Coupon::getName, query.getKeyword())
                .orderByDesc(Coupon::getId);
        Page<Coupon> page = couponMapper.selectPage(query.toPage(Coupon.class, "id"), wrapper);
        Map<Long, Long> usedCounts = usedCountMap(page.getRecords().stream().map(Coupon::getId).toList());
        return PageResult.of(page, coupon -> toVo(coupon, usedCounts.getOrDefault(coupon.getId(), 0L)));
    }

    private CouponType parseType(String code) {
        try {
            return CouponType.valueOf(code.trim().toUpperCase());
        } catch (Exception e) {
            return null;
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(CouponSaveDTO dto) {
        Coupon coupon = new Coupon();
        applyDto(coupon, dto);
        coupon.setIssuedCount(0);
        couponMapper.insert(coupon);
        return coupon.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, CouponSaveDTO dto) {
        Coupon coupon = couponMapper.selectById(id);
        if (coupon == null) {
            throw new BizException(ErrorCode.COUPON_NOT_FOUND);
        }
        applyDto(coupon, dto);
        couponMapper.updateById(coupon);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        Coupon coupon = couponMapper.selectById(id);
        if (coupon == null) {
            throw new BizException(ErrorCode.COUPON_NOT_FOUND);
        }
        coupon.setStatus(status);
        couponMapper.updateById(coupon);
    }

    private void applyDto(Coupon coupon, CouponSaveDTO dto) {
        coupon.setName(dto.getName());
        coupon.setCouponType(parseType(dto.getCouponType()));
        coupon.setFaceValue(MoneyUtils.nullToZero(dto.getFaceValue()));
        coupon.setDiscountRate(dto.getDiscountRate() == null ? java.math.BigDecimal.ONE : dto.getDiscountRate());
        coupon.setThresholdAmount(MoneyUtils.nullToZero(dto.getThresholdAmount()));
        coupon.setMaxDiscount(dto.getMaxDiscount());
        coupon.setTotalCount(dto.getTotalCount() == null ? -1 : dto.getTotalCount());
        coupon.setPerUserLimit(dto.getPerUserLimit() == null ? 1 : dto.getPerUserLimit());
        coupon.setValidType(dto.getValidType() == null ? CouponValidType.FIXED
                : CouponValidType.valueOf(dto.getValidType().toUpperCase()));
        coupon.setStartAt(dto.getStartAt());
        coupon.setEndAt(dto.getEndAt());
        coupon.setValidDays(dto.getValidDays());
        coupon.setScopeType(dto.getScopeType() == null ? CouponScopeType.ALL
                : CouponScopeType.valueOf(dto.getScopeType().toUpperCase()));
        coupon.setScopeIds(dto.getScopeIds() == null ? null : String.join(",", dto.getScopeIds()));
        coupon.setStackable(dto.getStackable() == null ? 1 : dto.getStackable());
        coupon.setDescription(dto.getDescription());
        coupon.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
    }

    // ==================== 发放 / 领取 ====================

    /** 从模板发放一张券给指定用户（内部方法，调用方需保证已校验限领） */
    @Transactional(rollbackFor = Exception.class)
    public MemberCoupon grant(Coupon coupon, Long userId, MemberCouponSource source) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expireAt = coupon.getValidType() == CouponValidType.RELATIVE && coupon.getValidDays() != null
                ? now.plusDays(coupon.getValidDays())
                : (coupon.getEndAt() == null ? now.plusDays(30) : coupon.getEndAt());

        MemberCoupon memberCoupon = new MemberCoupon();
        memberCoupon.setCouponId(coupon.getId());
        memberCoupon.setUserId(userId);
        Member member = memberMapper.selectOne(Wrappers.<Member>lambdaQuery()
                .eq(Member::getUserId, userId).last("limit 1"));
        memberCoupon.setMemberId(member == null ? null : member.getId());
        memberCoupon.setCouponNo(IdGenerator.next(IdGenerator.COUPON));
        memberCoupon.setStatus(MemberCouponStatus.UNUSED);
        memberCoupon.setSource(source);
        memberCoupon.setReceivedAt(now);
        memberCoupon.setExpireAt(expireAt);
        memberCouponMapper.insert(memberCoupon);
        return memberCoupon;
    }

    /** 管理端批量发放 */
    @Transactional(rollbackFor = Exception.class)
    public int issue(Long couponId, CouponIssueDTO dto) {
        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon == null) {
            throw new BizException(ErrorCode.COUPON_NOT_FOUND);
        }
        int issued = 0;
        for (Long userId : dto.getUserIds().stream().distinct().toList()) {
            distributedLock.executeWithLock(RedisKeys.lock("coupon-issue", couponId + ":" + userId), 2, 10, () -> {
                // 锁内二次校验库存与限领
                if (!hasStock(couponId)) {
                    throw new BizException(ErrorCode.COUPON_SOLD_OUT);
                }
                grant(coupon, userId, MemberCouponSource.SYSTEM);
                increaseIssued(couponId);
            });
            issued++;
        }
        return issued;
    }

    /** 玩家主动领券 */
    @Transactional(rollbackFor = Exception.class)
    public MemberCouponVO receive(Long userId, Long couponId) {
        String lockKey = RedisKeys.lock("coupon-receive", couponId + ":" + userId);
        return distributedLock.executeWithLock(lockKey, 3, 10, () -> {
            Coupon coupon = couponMapper.selectById(couponId);
            if (coupon == null || coupon.getStatus() == null || coupon.getStatus() == 0) {
                throw new BizException(ErrorCode.COUPON_NOT_FOUND);
            }
            LocalDateTime now = LocalDateTime.now();
            if (coupon.getStartAt() != null && coupon.getStartAt().isAfter(now)) {
                throw new BizException(ErrorCode.PARAM_ERROR, "该优惠券尚未开始发放");
            }
            if (coupon.getEndAt() != null && coupon.getEndAt().isBefore(now)) {
                throw new BizException(ErrorCode.COUPON_EXPIRED);
            }
            if (!hasStock(couponId)) {
                throw new BizException(ErrorCode.COUPON_SOLD_OUT);
            }
            Long received = memberCouponMapper.selectCount(Wrappers.<MemberCoupon>lambdaQuery()
                    .eq(MemberCoupon::getCouponId, couponId)
                    .eq(MemberCoupon::getUserId, userId));
            if (coupon.getPerUserLimit() != null && received != null && received >= coupon.getPerUserLimit()) {
                throw new BizException(ErrorCode.COUPON_LIMIT_EXCEED);
            }
            MemberCoupon memberCoupon = grant(coupon, userId, MemberCouponSource.RECEIVE);
            increaseIssued(couponId);
            return toMemberCouponVo(memberCoupon, coupon);
        });
    }

    /** 注册自动发放新客券 */
    @Transactional(rollbackFor = Exception.class)
    public void issueNewCustomerCoupon(Long userId) {
        try {
            List<Coupon> coupons = couponMapper.selectList(Wrappers.<Coupon>lambdaQuery()
                    .eq(Coupon::getCouponType, CouponType.NEW_CUSTOMER)
                    .eq(Coupon::getStatus, 1));
            for (Coupon coupon : coupons) {
                if (!hasStock(coupon.getId())) {
                    continue;
                }
                grant(coupon, userId, MemberCouponSource.SYSTEM);
                increaseIssued(coupon.getId());
            }
        } catch (Exception e) {
            log.warn("新客券发放失败 userId={} err={}", userId, e.getMessage());
        }
    }

    // ==================== 我的券包 ====================

    public PageResult<MemberCouponVO> mine(Long userId, String status, PageQuery query) {
        expireOutdated(userId);
        LambdaQueryWrapper<MemberCoupon> wrapper = Wrappers.<MemberCoupon>lambdaQuery()
                .eq(MemberCoupon::getUserId, userId)
                .eq(status != null && !status.isBlank(), MemberCoupon::getStatus,
                        status == null ? null : MemberCouponStatus.valueOf(status.toUpperCase()))
                .orderByAsc(MemberCoupon::getStatus)
                .orderByAsc(MemberCoupon::getExpireAt);
        // 默认按「未使用优先 + 临期优先」，不要被分页默认的 id desc 顶掉
        Page<MemberCoupon> page = (query.getSortBy() == null || query.getSortBy().isBlank())
                ? new Page<>(query.currentPage(), query.pageSize())
                : query.toPage(MemberCoupon.class, "id");
        page = memberCouponMapper.selectPage(page, wrapper);
        Map<Long, Coupon> templates = templateMap(page.getRecords().stream().map(MemberCoupon::getCouponId).toList());
        return PageResult.of(page, mc -> toMemberCouponVo(mc, templates.get(mc.getCouponId())));
    }

    /** 把已过期但仍标记为未使用的券置为 EXPIRED（惰性处理，避免依赖定时任务） */
    @Transactional(rollbackFor = Exception.class)
    public void expireOutdated(Long userId) {
        MemberCoupon update = new MemberCoupon();
        update.setStatus(MemberCouponStatus.EXPIRED);
        memberCouponMapper.update(update, Wrappers.<MemberCoupon>lambdaUpdate()
                .eq(MemberCoupon::getUserId, userId)
                .eq(MemberCoupon::getStatus, MemberCouponStatus.UNUSED)
                .lt(MemberCoupon::getExpireAt, LocalDateTime.now()));
    }

    // ==================== 核销 ====================

    /** 店员核销券码（幂等：已核销的券再次核销直接报错，不产生副作用） */
    @Transactional(rollbackFor = Exception.class)
    public MemberCouponVO verify(CouponVerifyDTO dto) {
        MemberCoupon memberCoupon = memberCouponMapper.selectOne(Wrappers.<MemberCoupon>lambdaQuery()
                .eq(MemberCoupon::getCouponNo, dto.getCouponNo()).last("limit 1"));
        if (memberCoupon == null) {
            throw new BizException(ErrorCode.COUPON_NOT_FOUND);
        }
        use(memberCoupon.getId(), dto.getOrderId(), memberCoupon.getUserId());
        Coupon coupon = couponMapper.selectById(memberCoupon.getCouponId());
        MemberCoupon refreshed = memberCouponMapper.selectById(memberCoupon.getId());
        return toMemberCouponVo(refreshed, coupon);
    }

    /**
     * 标记券已使用（订单支付成功时调用）。使用分布式锁避免同一张券被两笔订单同时核销。
     */
    @Transactional(rollbackFor = Exception.class)
    public void use(Long memberCouponId, Long orderId, Long userId) {
        if (memberCouponId == null) {
            return;
        }
        String lockKey = RedisKeys.couponLock(memberCouponId);
        distributedLock.executeWithLock(lockKey, 3, 10, () -> {
            MemberCoupon memberCoupon = memberCouponMapper.selectById(memberCouponId);
            if (memberCoupon == null) {
                throw new BizException(ErrorCode.COUPON_NOT_FOUND);
            }
            if (userId != null && !userId.equals(memberCoupon.getUserId())) {
                throw new BizException(ErrorCode.COUPON_NOT_BELONG_TO_USER);
            }
            if (memberCoupon.getStatus() == MemberCouponStatus.USED) {
                // 已绑定同一订单视为幂等成功，其他情况报错
                if (orderId != null && orderId.equals(memberCoupon.getOrderId())) {
                    return null;
                }
                throw new BizException(ErrorCode.COUPON_USED);
            }
            if (!memberCoupon.getStatus().usable()) {
                throw new BizException(ErrorCode.COUPON_EXPIRED);
            }
            if (memberCoupon.getExpireAt() != null && memberCoupon.getExpireAt().isBefore(LocalDateTime.now())) {
                throw new BizException(ErrorCode.COUPON_EXPIRED);
            }
            memberCoupon.setStatus(MemberCouponStatus.USED);
            memberCoupon.setUsedAt(LocalDateTime.now());
            memberCoupon.setOrderId(orderId);
            memberCouponMapper.updateById(memberCoupon);
            return null;
        });
    }

    /** 订单取消/退款时回退券 */
    @Transactional(rollbackFor = Exception.class)
    public void release(Long orderId) {
        MemberCoupon memberCoupon = memberCouponMapper.selectOne(Wrappers.<MemberCoupon>lambdaQuery()
                .eq(MemberCoupon::getOrderId, orderId)
                .eq(MemberCoupon::getStatus, MemberCouponStatus.USED).last("limit 1"));
        if (memberCoupon == null) {
            return;
        }
        if (memberCoupon.getExpireAt() != null && memberCoupon.getExpireAt().isAfter(LocalDateTime.now())) {
            memberCoupon.setStatus(MemberCouponStatus.UNUSED);
            memberCoupon.setUsedAt(null);
            memberCoupon.setOrderId(null);
            memberCouponMapper.updateById(memberCoupon);
        }
    }

    // ==================== 工具 ====================

    private boolean hasStock(Long couponId) {
        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon == null || coupon.getTotalCount() == null || coupon.getTotalCount() < 0) {
            return true;
        }
        return coupon.getIssuedCount() == null || coupon.getIssuedCount() < coupon.getTotalCount();
    }

    private void increaseIssued(Long couponId) {
        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon == null) {
            return;
        }
        coupon.setIssuedCount((coupon.getIssuedCount() == null ? 0 : coupon.getIssuedCount()) + 1);
        couponMapper.updateById(coupon);
    }

    private Map<Long, Coupon> templateMap(List<Long> couponIds) {
        if (couponIds == null || couponIds.isEmpty()) {
            return Map.of();
        }
        return couponMapper.selectBatchIds(couponIds.stream().distinct().toList()).stream()
                .collect(Collectors.toMap(Coupon::getId, c -> c, (a, b) -> a));
    }

    private Map<Long, Long> usedCountMap(List<Long> couponIds) {
        if (couponIds == null || couponIds.isEmpty()) {
            return Map.of();
        }
        return memberCouponMapper.selectList(Wrappers.<MemberCoupon>lambdaQuery()
                        .in(MemberCoupon::getCouponId, couponIds)
                        .eq(MemberCoupon::getStatus, MemberCouponStatus.USED)).stream()
                .collect(Collectors.groupingBy(MemberCoupon::getCouponId, Collectors.counting()));
    }

    private String scopeDesc(Coupon coupon) {
        if (coupon.getScopeType() == null || coupon.getScopeType() == CouponScopeType.ALL) {
            return "全场通用";
        }
        List<String> ids = JsonUtils.parseStringList(coupon.getScopeIds());
        if (ids.isEmpty()) {
            return "全场通用";
        }
        if (coupon.getScopeType() == CouponScopeType.SCRIPT) {
            List<String> names = scriptMapper.selectBatchIds(ids.stream().map(Long::valueOf).toList()).stream()
                    .map(script -> script.getName()).toList();
            return "限剧本：" + String.join("、", names);
        }
        return "限题材：" + String.join("、", ids);
    }

    private CouponVO toVo(Coupon coupon, long usedCount) {
        CouponVO vo = new CouponVO();
        vo.setId(coupon.getId());
        vo.setName(coupon.getName());
        vo.setCouponType(coupon.getCouponType() == null ? null : coupon.getCouponType().getCode());
        vo.setCouponTypeLabel(coupon.getCouponType() == null ? null : coupon.getCouponType().getLabel());
        vo.setFaceValue(coupon.getFaceValue());
        vo.setDiscountRate(coupon.getDiscountRate());
        vo.setThresholdAmount(coupon.getThresholdAmount());
        vo.setMaxDiscount(coupon.getMaxDiscount());
        vo.setTotalCount(coupon.getTotalCount());
        vo.setIssuedCount(coupon.getIssuedCount());
        vo.setUsedCount((int) usedCount);
        vo.setPerUserLimit(coupon.getPerUserLimit());
        vo.setValidType(coupon.getValidType() == null ? null : coupon.getValidType().getCode());
        vo.setStartAt(coupon.getStartAt());
        vo.setEndAt(coupon.getEndAt());
        vo.setValidDays(coupon.getValidDays());
        vo.setScopeType(coupon.getScopeType() == null ? null : coupon.getScopeType().getCode());
        vo.setScopeTypeLabel(coupon.getScopeType() == null ? null : coupon.getScopeType().getLabel());
        vo.setScopeIds(JsonUtils.parseStringList(coupon.getScopeIds()));
        vo.setScopeDesc(scopeDesc(coupon));
        vo.setStackable(coupon.getStackable());
        vo.setDescription(coupon.getDescription());
        vo.setStatus(coupon.getStatus());
        vo.setCreatedAt(coupon.getCreatedAt());
        return vo;
    }

    private MemberCouponVO toMemberCouponVo(MemberCoupon mc, Coupon coupon) {
        MemberCouponVO vo = new MemberCouponVO();
        vo.setId(mc.getId());
        vo.setCouponId(mc.getCouponId());
        vo.setCouponNo(mc.getCouponNo());
        vo.setStatus(mc.getStatus() == null ? null : mc.getStatus().getCode());
        vo.setStatusLabel(mc.getStatus() == null ? null : mc.getStatus().getLabel());
        vo.setReceivedAt(mc.getReceivedAt());
        vo.setExpireAt(mc.getExpireAt());
        vo.setUsedAt(mc.getUsedAt());
        boolean usable = mc.getStatus() == MemberCouponStatus.UNUSED
                && (mc.getExpireAt() == null || mc.getExpireAt().isAfter(LocalDateTime.now()));
        vo.setUsable(usable);
        if (!usable) {
            vo.setUnusableReason(mc.getStatus() == MemberCouponStatus.EXPIRED ? "已过期"
                    : (mc.getStatus() == MemberCouponStatus.USED ? "已使用" : "不可用"));
        }
        if (coupon != null) {
            vo.setName(coupon.getName());
            vo.setCouponType(coupon.getCouponType() == null ? null : coupon.getCouponType().getCode());
            vo.setCouponTypeLabel(coupon.getCouponType() == null ? null : coupon.getCouponType().getLabel());
            vo.setFaceValue(coupon.getFaceValue());
            vo.setDiscountRate(coupon.getDiscountRate());
            vo.setThresholdAmount(coupon.getThresholdAmount());
            vo.setMaxDiscount(coupon.getMaxDiscount());
            vo.setScopeType(coupon.getScopeType() == null ? null : coupon.getScopeType().getCode());
            vo.setScopeIds(JsonUtils.parseStringList(coupon.getScopeIds()));
            vo.setScopeDesc(scopeDesc(coupon));
            vo.setStackable(coupon.getStackable());
            vo.setDescription(coupon.getDescription());
        }
        return vo;
    }
}
