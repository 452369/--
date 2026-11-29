package com.jubensha.store.group.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jubensha.store.group.entity.ScriptGroup;
import org.apache.ibatis.annotations.Mapper;

/**
 * 拼局 Mapper。单表 CRUD 由 MyBatis-Plus 提供，复杂聚合在 Service 层用 QueryWrapper 组装。
 */
@Mapper
public interface ScriptGroupMapper extends BaseMapper<ScriptGroup> {
}
