package com.jubensha.store.statistics.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jubensha.store.statistics.entity.DailyStat;
import org.apache.ibatis.annotations.Mapper;

/**
 * 每日统计快照 Mapper。单表 CRUD 由 MyBatis-Plus 提供，复杂聚合在 Service 层用 QueryWrapper 组装。
 */
@Mapper
public interface DailyStatMapper extends BaseMapper<DailyStat> {
}
