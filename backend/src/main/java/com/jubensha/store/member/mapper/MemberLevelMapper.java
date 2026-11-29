package com.jubensha.store.member.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jubensha.store.member.entity.MemberLevel;
import org.apache.ibatis.annotations.Mapper;

/**
 * 会员等级 Mapper。单表 CRUD 由 MyBatis-Plus 提供，复杂聚合在 Service 层用 QueryWrapper 组装。
 */
@Mapper
public interface MemberLevelMapper extends BaseMapper<MemberLevel> {
}
