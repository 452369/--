package com.jubensha.store.community.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jubensha.store.community.entity.ReviewLike;
import org.apache.ibatis.annotations.Mapper;

/**
 * 评价点赞 Mapper。单表 CRUD 由 MyBatis-Plus 提供，复杂聚合在 Service 层用 QueryWrapper 组装。
 */
@Mapper
public interface ReviewLikeMapper extends BaseMapper<ReviewLike> {
}
