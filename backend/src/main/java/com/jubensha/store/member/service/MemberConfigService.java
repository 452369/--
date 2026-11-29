package com.jubensha.store.member.service;

import com.jubensha.store.member.dto.MemberLevelSaveDTO;
import com.jubensha.store.member.dto.RechargeRuleSaveDTO;
import com.jubensha.store.member.entity.MemberLevel;
import com.jubensha.store.member.vo.MemberLevelVO;
import com.jubensha.store.member.vo.RechargeRuleVO;
import java.util.List;
import java.util.Map;

/**
 * MemberConfigService 服务接口。
 */
public interface MemberConfigService {

    List<MemberLevelVO> levels();

    Long saveLevel(MemberLevelSaveDTO dto);

    List<RechargeRuleVO> rechargeRules();

    Long saveRechargeRule(RechargeRuleSaveDTO dto);

    Map<Long, MemberLevel> levelMap();
}
