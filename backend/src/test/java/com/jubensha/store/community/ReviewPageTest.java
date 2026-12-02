package com.jubensha.store.community;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.community.dto.ReviewQueryDTO;
import com.jubensha.store.community.entity.Review;
import com.jubensha.store.community.entity.ReviewLike;
import com.jubensha.store.community.mapper.ReviewLikeMapper;
import com.jubensha.store.community.mapper.ReviewMapper;
import com.jubensha.store.community.service.impl.ReviewServiceImpl;
import com.jubensha.store.community.vo.ReviewVO;
import com.jubensha.store.dm.mapper.DmProfileMapper;
import com.jubensha.store.dm.service.DmService;
import com.jubensha.store.order.mapper.OrderMapper;
import com.jubensha.store.script.entity.Script;
import com.jubensha.store.script.mapper.ScriptMapper;
import com.jubensha.store.script.service.ScriptService;
import com.jubensha.store.session.mapper.PlaySessionMapper;
import com.jubensha.store.system.service.SystemConfigService;
import com.jubensha.store.user.entity.SysUser;
import com.jubensha.store.user.mapper.SysUserMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 评价分页点赞状态测试：一次批量查询替代逐条 COUNT。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("评价分页点赞状态")
class ReviewPageTest {

    @Mock private ReviewMapper reviewMapper;
    @Mock private ReviewLikeMapper reviewLikeMapper;
    @Mock private OrderMapper orderMapper;
    @Mock private ScriptMapper scriptMapper;
    @Mock private DmProfileMapper dmProfileMapper;
    @Mock private SysUserMapper sysUserMapper;
    @Mock private ScriptService scriptService;
    @Mock private DmService dmService;
    @Mock private SystemConfigService configService;
    @Mock private PlaySessionMapper sessionMapper;

    @InjectMocks
    private ReviewServiceImpl reviewService;

    private Review review(long id, long scriptId, long userId) {
        Review review = new Review();
        review.setId(id);
        review.setScriptId(scriptId);
        review.setUserId(userId);
        review.setDmId(50L);
        review.setContent("评价" + id);
        return review;
    }

    @Test
    @DisplayName("批量查询点赞状态并正确映射到 VO")
    void pageUsesBatchLikeQuery() {
        Page<Review> page = new Page<>(1, 10);
        page.setRecords(List.of(review(1L, 10L, 100L), review(2L, 11L, 101L)));
        page.setTotal(2);

        Script script1 = new Script();
        script1.setId(10L);
        script1.setName("年轮");
        Script script2 = new Script();
        script2.setId(11L);
        script2.setName("古木吟");
        SysUser user = new SysUser();
        user.setId(100L);
        user.setNickname("推理狂魔");

        ReviewLike like = new ReviewLike();
        like.setReviewId(1L);

        when(reviewMapper.selectPage(any(), any(Wrapper.class))).thenReturn(page);
        when(scriptMapper.selectBatchIds(any())).thenReturn(List.of(script1, script2));
        when(dmProfileMapper.selectBatchIds(any())).thenReturn(List.of());
        when(sysUserMapper.selectBatchIds(any())).thenReturn(List.of(user));
        when(reviewLikeMapper.selectList(any(Wrapper.class))).thenReturn(List.of(like));

        PageResult<ReviewVO> result = reviewService.page(new ReviewQueryDTO(), 100L);

        assertThat(result.getRecords()).hasSize(2);
        assertThat(result.getRecords().get(0).getLiked()).isTrue();
        assertThat(result.getRecords().get(1).getLiked()).isFalse();
        verify(reviewLikeMapper, times(1)).selectList(any(Wrapper.class));
        verify(reviewLikeMapper, never()).selectCount(any(Wrapper.class));
    }

    @Test
    @DisplayName("评价未关联 DM 时列表不抛 NPE")
    void pageHandlesNullDmId() {
        Review noDmReview = review(1L, 10L, 100L);
        noDmReview.setDmId(null);
        Page<Review> page = new Page<>(1, 10);
        page.setRecords(List.of(noDmReview));
        page.setTotal(1);

        Script script = new Script();
        script.setId(10L);
        script.setName("年轮");
        SysUser user = new SysUser();
        user.setId(100L);
        user.setNickname("推理狂魔");

        when(reviewMapper.selectPage(any(), any(Wrapper.class))).thenReturn(page);
        when(scriptMapper.selectBatchIds(any())).thenReturn(List.of(script));
        when(sysUserMapper.selectBatchIds(any())).thenReturn(List.of(user));

        PageResult<ReviewVO> result = reviewService.page(new ReviewQueryDTO(), null);

        assertThat(result.getRecords()).hasSize(1);
        assertThat(result.getRecords().get(0).getDmName()).isNull();
        verify(dmProfileMapper, never()).selectBatchIds(any());
    }

    @Test
    @DisplayName("匿名访问不查询点赞状态")
    void anonymousPageSkipsLikeQuery() {
        Page<Review> page = new Page<>(1, 10);
        page.setRecords(List.of(review(1L, 10L, 100L)));
        page.setTotal(1);

        Script script = new Script();
        script.setId(10L);
        script.setName("年轮");
        SysUser user = new SysUser();
        user.setId(100L);
        user.setNickname("推理狂魔");

        when(reviewMapper.selectPage(any(), any(Wrapper.class))).thenReturn(page);
        when(scriptMapper.selectBatchIds(any())).thenReturn(List.of(script));
        when(dmProfileMapper.selectBatchIds(any())).thenReturn(List.of());
        when(sysUserMapper.selectBatchIds(any())).thenReturn(List.of(user));

        PageResult<ReviewVO> result = reviewService.page(new ReviewQueryDTO(), null);

        assertThat(result.getRecords().get(0).getLiked()).isNull();
        verify(reviewLikeMapper, never()).selectList(any(Wrapper.class));
        verify(reviewLikeMapper, never()).selectCount(any(Wrapper.class));
    }
}
