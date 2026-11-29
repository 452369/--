package com.jubensha.store.member.service.impl;

import com.jubensha.store.member.service.MemberConfigService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.member.dto.MemberLevelSaveDTO;
import com.jubensha.store.member.dto.RechargeRuleSaveDTO;
import com.jubensha.store.member.entity.Member;
import com.jubensha.store.member.entity.MemberLevel;
import com.jubensha.store.member.entity.RechargeRule;
import com.jubensha.store.member.mapper.MemberLevelMapper;
import com.jubensha.store.member.mapper.MemberMapper;
import com.jubensha.store.member.mapper.RechargeRuleMapper;
import com.jubensha.store.member.vo.MemberLevelVO;
import com.jubensha.store.member.vo.RechargeRuleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 会员配置服务：等级折扣体系 + 储值赠额规则（可配置化，避免写死在代码里）。
 */
@Service
@RequiredArgsConstructor
public class MemberConfigServiceImpl implements MemberConfigService {

    private final MemberLevelMapper memberLevelMapper;
    private final RechargeRuleMapper rechargeRuleMapper;
    private final MemberMapper memberMapper;

    // ==================== 等级 ====================

    public List<MemberLevelVO> levels() {
        List<MemberLevel> levels = memberLevelMapper.selectList(Wrappers.<MemberLevel>lambdaQuery()
                .orderByAsc(MemberLevel::getLevelOrder));
        Map<Long, Long> counts = memberMapper.selectList(Wrappers.<Member>lambdaQuery()).stream()
                .collect(Collectors.groupingBy(Member::getLevelId, Collectors.counting()));
        return levels.stream().map(level -> {
            MemberLevelVO vo = new MemberLevelVO();
            vo.setId(level.getId());
            vo.setCode(level.getCode());
            vo.setName(level.getName());
            vo.setLevelOrder(level.getLevelOrder());
            vo.setDiscountRate(level.getDiscountRate());
            vo.setUpgradeAmount(level.getUpgradeAmount());
            vo.setPointsRate(level.getPointsRate());
            vo.setIcon(level.getIcon());
            vo.setBenefits(level.getBenefits());
            vo.setMemberCount(counts.getOrDefault(level.getId(), 0L));
            return vo;
        }).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long saveLevel(MemberLevelSaveDTO dto) {
        MemberLevel level;
        if (dto.getId() != null) {
            level = memberLevelMapper.selectById(dto.getId());
            if (level == null) {
                throw new BizException(ErrorCode.MEMBER_LEVEL_NOT_FOUND);
            }
        } else {
            Long exists = memberLevelMapper.selectCount(Wrappers.<MemberLevel>lambdaQuery()
                    .eq(MemberLevel::getCode, dto.getCode()));
            if (exists != null && exists > 0) {
                throw new BizException(ErrorCode.PARAM_ERROR, "等级编码已存在");
            }
            level = new MemberLevel();
        }
        level.setCode(dto.getCode());
        level.setName(dto.getName());
        level.setLevelOrder(dto.getLevelOrder() == null ? 1 : dto.getLevelOrder());
        level.setDiscountRate(dto.getDiscountRate());
        level.setUpgradeAmount(dto.getUpgradeAmount());
        level.setPointsRate(dto.getPointsRate());
        level.setIcon(dto.getIcon());
        level.setBenefits(dto.getBenefits());
        if (level.getId() == null) {
            memberLevelMapper.insert(level);
        } else {
            memberLevelMapper.updateById(level);
        }
        return level.getId();
    }

    // ==================== 储值规则 ====================

    public List<RechargeRuleVO> rechargeRules() {
        return rechargeRuleMapper.selectList(Wrappers.<RechargeRule>lambdaQuery()
                        .orderByAsc(RechargeRule::getSort, RechargeRule::getRechargeAmount)).stream()
                .map(rule -> {
                    RechargeRuleVO vo = new RechargeRuleVO();
                    vo.setId(rule.getId());
                    vo.setName(rule.getName());
                    vo.setRechargeAmount(rule.getRechargeAmount());
                    vo.setGiftAmount(rule.getGiftAmount());
                    vo.setGiftPoints(rule.getGiftPoints());
                    vo.setStartAt(rule.getStartAt());
                    vo.setEndAt(rule.getEndAt());
                    vo.setStatus(rule.getStatus());
                    vo.setSort(rule.getSort());
                    return vo;
                }).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long saveRechargeRule(RechargeRuleSaveDTO dto) {
        RechargeRule rule;
        if (dto.getId() != null) {
            rule = rechargeRuleMapper.selectById(dto.getId());
            if (rule == null) {
                throw new BizException(ErrorCode.RECHARGE_RULE_NOT_FOUND);
            }
        } else {
            rule = new RechargeRule();
        }
        rule.setName(dto.getName());
        rule.setRechargeAmount(dto.getRechargeAmount());
        rule.setGiftAmount(dto.getGiftAmount());
        rule.setGiftPoints(dto.getGiftPoints());
        rule.setStartAt(dto.getStartAt());
        rule.setEndAt(dto.getEndAt());
        rule.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        rule.setSort(dto.getSort() == null ? 0 : dto.getSort());
        if (rule.getId() == null) {
            rechargeRuleMapper.insert(rule);
        } else {
            rechargeRuleMapper.updateById(rule);
        }
        return rule.getId();
    }

    /** levelId -> level，供其他服务复用 */
    public Map<Long, MemberLevel> levelMap() {
        return memberLevelMapper.selectList(null).stream()
                .collect(Collectors.toMap(MemberLevel::getId, Function.identity(), (a, b) -> a));
    }
}
