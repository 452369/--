package com.jubensha.store.dm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jubensha.store.dm.entity.DmSchedule;
import org.apache.ibatis.annotations.Mapper;

/**
 * DM 排班 Mapper。单表 CRUD 由 MyBatis-Plus 提供，复杂聚合在 Service 层用 QueryWrapper 组装。
 */
@Mapper
public interface DmScheduleMapper extends BaseMapper<DmSchedule> {
}
