package com.jubensha.store.community.service.impl;

import com.jubensha.store.community.service.ReviewService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.common.util.JsonUtils;
import com.jubensha.store.community.dto.ReviewCreateDTO;
import com.jubensha.store.community.dto.ReviewQueryDTO;
import com.jubensha.store.community.entity.Review;
import com.jubensha.store.community.entity.ReviewLike;
import com.jubensha.store.community.enums.ReviewStatus;
import com.jubensha.store.community.mapper.ReviewLikeMapper;
import com.jubensha.store.community.mapper.ReviewMapper;
import com.jubensha.store.community.vo.ReviewSummaryVO;
import com.jubensha.store.community.vo.ReviewVO;
import com.jubensha.store.dm.entity.DmProfile;
import com.jubensha.store.dm.mapper.DmProfileMapper;
import com.jubensha.store.dm.service.DmService;
import com.jubensha.store.order.entity.Order;
import com.jubensha.store.order.enums.OrderStatus;
import com.jubensha.store.order.mapper.OrderMapper;
import com.jubensha.store.script.entity.Script;
import com.jubensha.store.script.mapper.ScriptMapper;
import com.jubensha.store.script.service.ScriptService;
import com.jubensha.store.system.service.SystemConfigService;
import com.jubensha.store.user.entity.SysUser;
import com.jubensha.store.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 评价服务。
 *
 * <p><b>业务规则：评价必须基于「已完成」订单，每个订单只能评价一次（数据库唯一索引兜底）。</b></p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewMapper reviewMapper;
    private final ReviewLikeMapper reviewLikeMapper;
    private final OrderMapper orderMapper;
    private final ScriptMapper scriptMapper;
    private final DmProfileMapper dmProfileMapper;
    private final SysUserMapper sysUserMapper;
    private final ScriptService scriptService;
    private final DmService dmService;
    private final SystemConfigService configService;
    private final com.jubensha.store.session.mapper.PlaySessionMapper sessionMapper;

    public PageResult<ReviewVO> page(ReviewQueryDTO query, Long currentUserId) {
        LambdaQueryWrapper<Review> wrapper = Wrappers.<Review>lambdaQuery()
                .eq(query.getScriptId() != null, Review::getScriptId, query.getScriptId())
                .eq(query.getDmId() != null, Review::getDmId, query.getDmId())
                .eq(query.getStatus() != null && !query.getStatus().isBlank(), Review::getStatus,
                        query.getStatus() == null ? null : ReviewStatus.valueOf(query.getStatus().toUpperCase()))
                .eq(Boolean.TRUE.equals(query.getOnlySpoiler()), Review::getIsSpoiler, 1);
        if (Boolean.TRUE.equals(query.getMine())) {
            wrapper.eq(Review::getUserId, currentUserId);
        } else if (query.getUserId() != null) {
            wrapper.eq(Review::getUserId, query.getUserId());
        }
        wrapper.orderByDesc(Review::getId);
        Page<Review> page = reviewMapper.selectPage(query.toPage(Review.class, "id"), wrapper);
        List<Review> records = page.getRecords();
        if (records.isEmpty()) {
            return PageResult.of(page, review -> toVo(review, currentUserId, null, null, null, Set.of()));
        }
        final Set<Long> likedIds;
        if (currentUserId == null) {
            likedIds = Set.of();
        } else {
            likedIds = reviewLikeMapper.selectList(Wrappers.<ReviewLike>lambdaQuery()
                            .eq(ReviewLike::getUserId, currentUserId)
                            .in(ReviewLike::getReviewId, records.stream().map(Review::getId).toList()))
                    .stream().map(ReviewLike::getReviewId).collect(Collectors.toSet());
        }
        Map<Long, Script> scripts = scriptMapper.selectBatchIds(records.stream()
                        .map(Review::getScriptId).filter(Objects::nonNull).distinct().toList()).stream()
                .collect(Collectors.toMap(Script::getId, Function.identity(), (a, b) -> a));
        Map<Long, DmProfile> dms = records.stream().map(Review::getDmId).filter(Objects::nonNull).distinct().toList()
                .isEmpty() ? Collections.emptyMap()
                : dmProfileMapper.selectBatchIds(records.stream().map(Review::getDmId)
                        .filter(Objects::nonNull).distinct().toList()).stream()
                .collect(Collectors.toMap(DmProfile::getId, Function.identity(), (a, b) -> a));
        Map<Long, SysUser> users = sysUserMapper.selectBatchIds(records.stream()
                        .map(Review::getUserId).filter(Objects::nonNull).distinct().toList()).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));
        return PageResult.of(page, review -> toVo(review, currentUserId,
                scripts.get(review.getScriptId()), dms.get(review.getDmId()), users.get(review.getUserId()), likedIds));
    }

    /** 发布评价：校验订单归属与完成状态，然后回写剧本评分与 DM 评分 */
    @Transactional(rollbackFor = Exception.class)
    public ReviewVO create(ReviewCreateDTO dto, Long userId) {
        Order order = orderMapper.selectById(dto.getOrderId());
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (!Objects.equals(order.getUserId(), userId)) {
            throw new BizException(ErrorCode.ORDER_NOT_BELONG_TO_USER);
        }
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new BizException(ErrorCode.REVIEW_ORDER_NOT_FINISHED,
                    "订单当前状态为「" + order.getStatus().getLabel() + "」，打本结束后才能评价");
        }
        Long exists = reviewMapper.selectCount(Wrappers.<Review>lambdaQuery().eq(Review::getOrderId, dto.getOrderId()));
        if (exists != null && exists > 0) {
            throw new BizException(ErrorCode.REVIEW_ALREADY_EXISTS);
        }

        Review review = new Review();
        review.setOrderId(order.getId());
        review.setSessionId(order.getSessionId());
        review.setScriptId(order.getScriptId());
        review.setUserId(userId);
        review.setScore(dto.getScore());
        review.setDmScore(dto.getDmScore());
        review.setContent(dto.getContent());
        review.setIsSpoiler(Boolean.TRUE.equals(dto.getIsSpoiler()) ? 1 : 0);
        review.setImages(dto.getImages() == null ? null : String.join(",", dto.getImages()));
        review.setLikeCount(0);
        review.setReplyCount(0);
        review.setStatus(configService.getBoolean("review.auto.approve", true)
                ? ReviewStatus.APPROVED : ReviewStatus.PENDING);
        review.setDmId(resolveDmId(order.getSessionId()));
        reviewMapper.insert(review);

        refreshScriptRating(order.getScriptId());
        if (review.getDmId() != null) {
            refreshDmRating(review.getDmId());
        }
        return toVo(review, userId, scriptMapper.selectById(order.getScriptId()),
                review.getDmId() == null ? null : dmProfileMapper.selectById(review.getDmId()),
                sysUserMapper.selectById(userId), Set.of());
    }

    private Long resolveDmId(Long sessionId) {
        try {
            var session = sessionMapper.selectById(sessionId);
            return session == null ? null : session.getDmId();
        } catch (Exception e) {
            return null;
        }
    }

    /** 点赞 / 取消点赞（唯一索引保证不会重复计数） */
    @Transactional(rollbackFor = Exception.class)
    public boolean like(Long reviewId, Long userId) {
        Review review = reviewMapper.selectById(reviewId);
        if (review == null) {
            throw new BizException(ErrorCode.REVIEW_NOT_FOUND);
        }
        ReviewLike existing = reviewLikeMapper.selectOne(Wrappers.<ReviewLike>lambdaQuery()
                .eq(ReviewLike::getReviewId, reviewId).eq(ReviewLike::getUserId, userId).last("limit 1"));
        if (existing != null) {
            reviewLikeMapper.deleteById(existing.getId());
            review.setLikeCount(Math.max((review.getLikeCount() == null ? 0 : review.getLikeCount()) - 1, 0));
            reviewMapper.updateById(review);
            return false;
        }
        ReviewLike like = new ReviewLike();
        like.setReviewId(reviewId);
        like.setUserId(userId);
        reviewLikeMapper.insert(like);
        review.setLikeCount((review.getLikeCount() == null ? 0 : review.getLikeCount()) + 1);
        reviewMapper.updateById(review);
        return true;
    }

    /** 剧本评分分布 */
    public ReviewSummaryVO summary(Long scriptId) {
        List<Review> reviews = reviewMapper.selectList(Wrappers.<Review>lambdaQuery()
                .eq(Review::getScriptId, scriptId)
                .eq(Review::getStatus, ReviewStatus.APPROVED));
        ReviewSummaryVO vo = new ReviewSummaryVO();
        vo.setScriptId(scriptId);
        vo.setTotalCount((long) reviews.size());
        Map<Integer, Long> distribution = new HashMap<>();
        for (int i = 1; i <= 5; i++) {
            distribution.put(i, 0L);
        }
        for (Review review : reviews) {
            int score = review.getScore() == null ? 0 : review.getScore();
            distribution.merge(score, 1L, Long::sum);
        }
        vo.setDistribution(distribution);
        if (reviews.isEmpty()) {
            vo.setAvgScore(BigDecimal.ZERO);
            vo.setDmAvgScore(BigDecimal.ZERO);
            vo.setGoodRate(BigDecimal.ZERO);
            return vo;
        }
        BigDecimal avg = BigDecimal.valueOf(reviews.stream().mapToInt(r -> r.getScore() == null ? 0 : r.getScore())
                        .average().orElse(0)).setScale(2, RoundingMode.HALF_UP);
        vo.setAvgScore(avg);
        List<Review> withDm = reviews.stream().filter(r -> r.getDmScore() != null).toList();
        vo.setDmAvgScore(withDm.isEmpty() ? BigDecimal.ZERO
                : BigDecimal.valueOf(withDm.stream().mapToInt(Review::getDmScore).average().orElse(0))
                        .setScale(2, RoundingMode.HALF_UP));
        long good = reviews.stream().filter(r -> r.getScore() != null && r.getScore() >= 4).count();
        vo.setGoodRate(BigDecimal.valueOf(good * 100.0 / reviews.size()).setScale(2, RoundingMode.HALF_UP));
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long reviewId, String status) {
        Review review = reviewMapper.selectById(reviewId);
        if (review == null) {
            throw new BizException(ErrorCode.REVIEW_NOT_FOUND);
        }
        review.setStatus(ReviewStatus.valueOf(status.toUpperCase()));
        reviewMapper.updateById(review);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long reviewId) {
        Review review = reviewMapper.selectById(reviewId);
        if (review == null) {
            return;
        }
        reviewMapper.deleteById(reviewId);
        refreshScriptRating(review.getScriptId());
        if (review.getDmId() != null) {
            refreshDmRating(review.getDmId());
        }
    }

    /** 重算剧本平均分 */
    public void refreshScriptRating(Long scriptId) {
        List<Review> reviews = reviewMapper.selectList(Wrappers.<Review>lambdaQuery()
                .eq(Review::getScriptId, scriptId)
                .eq(Review::getStatus, ReviewStatus.APPROVED));
        if (reviews.isEmpty()) {
            scriptService.refreshRating(scriptId, BigDecimal.ZERO, 0);
            return;
        }
        BigDecimal avg = BigDecimal.valueOf(reviews.stream().mapToInt(r -> r.getScore() == null ? 0 : r.getScore())
                .average().orElse(0)).setScale(2, RoundingMode.HALF_UP);
        scriptService.refreshRating(scriptId, avg, reviews.size());
    }

    /** 重算 DM 平均分与好评率 */
    public void refreshDmRating(Long dmId) {
        List<Review> reviews = reviewMapper.selectList(Wrappers.<Review>lambdaQuery()
                .eq(Review::getDmId, dmId)
                .isNotNull(Review::getDmScore)
                .eq(Review::getStatus, ReviewStatus.APPROVED));
        if (reviews.isEmpty()) {
            return;
        }
        BigDecimal avg = BigDecimal.valueOf(reviews.stream().mapToInt(Review::getDmScore).average().orElse(0))
                .setScale(2, RoundingMode.HALF_UP);
        long good = reviews.stream().filter(r -> r.getDmScore() >= 4).count();
        BigDecimal goodRate = BigDecimal.valueOf(good * 100.0 / reviews.size()).setScale(2, RoundingMode.HALF_UP);
        dmService.refreshRating(dmId, avg, reviews.size(), goodRate);
    }

    private ReviewVO toVo(Review review, Long currentUserId, Script script, DmProfile dm, SysUser user,
                          Set<Long> likedIds) {
        ReviewVO vo = new ReviewVO();
        vo.setId(review.getId());
        vo.setOrderId(review.getOrderId());
        vo.setScriptId(review.getScriptId());
        vo.setDmId(review.getDmId());
        vo.setUserId(review.getUserId());
        vo.setScore(review.getScore());
        vo.setDmScore(review.getDmScore());
        vo.setContent(review.getContent());
        vo.setIsSpoiler(review.getIsSpoiler());
        vo.setImages(JsonUtils.parseStringList(review.getImages()));
        vo.setLikeCount(review.getLikeCount());
        vo.setReplyCount(review.getReplyCount());
        vo.setStatus(review.getStatus() == null ? null : review.getStatus().getCode());
        vo.setStatusLabel(review.getStatus() == null ? null : review.getStatus().getLabel());
        vo.setCreatedAt(review.getCreatedAt());
        if (currentUserId != null) {
            vo.setLiked(likedIds != null && likedIds.contains(review.getId()));
        }
        vo.setScriptName(script == null ? null : script.getName());
        vo.setScriptCover(script == null ? null : script.getCover());
        vo.setDmName(dm == null ? null : dm.getStageName());
        if (user != null) {
            vo.setUserNickname(user.getNickname());
            vo.setUserAvatar(user.getAvatar());
        }
        return vo;
    }
}
