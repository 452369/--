package com.jubensha.store.marketing.service;

import com.jubensha.store.common.result.PageQuery;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.marketing.dto.CouponIssueDTO;
import com.jubensha.store.marketing.dto.CouponQueryDTO;
import com.jubensha.store.marketing.dto.CouponSaveDTO;
import com.jubensha.store.marketing.dto.CouponVerifyDTO;
import com.jubensha.store.marketing.entity.Coupon;
import com.jubensha.store.marketing.entity.MemberCoupon;
import com.jubensha.store.marketing.enums.MemberCouponSource;
import com.jubensha.store.marketing.vo.CouponVO;
import com.jubensha.store.marketing.vo.MemberCouponVO;

/**
 * CouponService 服务接口。
 */
public interface CouponService {

    PageResult<CouponVO> page(CouponQueryDTO query);

    Long create(CouponSaveDTO dto);

    void update(Long id, CouponSaveDTO dto);

    void updateStatus(Long id, Integer status);

    MemberCoupon grant(Coupon coupon, Long userId, MemberCouponSource source);

    int issue(Long couponId, CouponIssueDTO dto);

    MemberCouponVO receive(Long userId, Long couponId);

    void issueNewCustomerCoupon(Long userId);

    PageResult<MemberCouponVO> mine(Long userId, String status, PageQuery query);

    void expireOutdated(Long userId);

    MemberCouponVO verify(CouponVerifyDTO dto);

    void use(Long memberCouponId, Long orderId, Long userId);

    void release(Long orderId);
}
