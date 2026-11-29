package com.jubensha.store.marketing.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jubensha.store.marketing.entity.MemberCoupon;
import org.apache.ibatis.annotations.Mapper;

/**
 * 会员券 Mapper。单表 CRUD 由 MyBatis-Plus 提供，复杂聚合在 Service 层用 QueryWrapper 组装。
 */
@Mapper
public interface MemberCouponMapper extends BaseMapper<MemberCoupon> {
}
