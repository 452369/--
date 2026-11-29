package com.jubensha.store.session.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jubensha.store.session.entity.PlaySession;
import org.apache.ibatis.annotations.Mapper;

/**
 * 场次 Mapper。单表 CRUD 由 MyBatis-Plus 提供，复杂聚合在 Service 层用 QueryWrapper 组装。
 */
@Mapper
public interface PlaySessionMapper extends BaseMapper<PlaySession> {
}
