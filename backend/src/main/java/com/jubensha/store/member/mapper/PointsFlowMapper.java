package com.jubensha.store.member.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jubensha.store.member.entity.PointsFlow;
import org.apache.ibatis.annotations.Mapper;

/**
 * 积分流水 Mapper。单表 CRUD 由 MyBatis-Plus 提供，复杂聚合在 Service 层用 QueryWrapper 组装。
 */
@Mapper
public interface PointsFlowMapper extends BaseMapper<PointsFlow> {
}
