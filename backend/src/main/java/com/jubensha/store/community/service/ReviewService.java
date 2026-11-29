package com.jubensha.store.community.service;

import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.community.dto.ReviewCreateDTO;
import com.jubensha.store.community.dto.ReviewQueryDTO;
import com.jubensha.store.community.vo.ReviewSummaryVO;
import com.jubensha.store.community.vo.ReviewVO;

/**
 * ReviewService 服务接口。
 */
public interface ReviewService {

    PageResult<ReviewVO> page(ReviewQueryDTO query, Long currentUserId);

    ReviewVO create(ReviewCreateDTO dto, Long userId);

    boolean like(Long reviewId, Long userId);

    ReviewSummaryVO summary(Long scriptId);

    void updateStatus(Long reviewId, String status);

    void delete(Long reviewId);

    void refreshScriptRating(Long scriptId);

    void refreshDmRating(Long dmId);
}
