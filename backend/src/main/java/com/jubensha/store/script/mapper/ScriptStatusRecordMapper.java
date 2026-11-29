package com.jubensha.store.script.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jubensha.store.script.entity.ScriptStatusRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 剧本状态/维修记录 Mapper。单表 CRUD 由 MyBatis-Plus 提供，复杂聚合在 Service 层用 QueryWrapper 组装。
 */
@Mapper
public interface ScriptStatusRecordMapper extends BaseMapper<ScriptStatusRecord> {
}
