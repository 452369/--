package com.jubensha.store.dm.service.impl;

import com.jubensha.store.dm.service.DmService;
import com.jubensha.store.dm.service.DmScheduleService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.common.security.SecurityUtils;
import com.jubensha.store.common.util.JsonUtils;
import com.jubensha.store.dm.dto.DmQueryDTO;
import com.jubensha.store.dm.dto.DmSaveDTO;
import com.jubensha.store.dm.entity.DmProfile;
import com.jubensha.store.dm.enums.DmLevel;
import com.jubensha.store.dm.enums.DmWorkStatus;
import com.jubensha.store.dm.mapper.DmProfileMapper;
import com.jubensha.store.dm.vo.DmDetailVO;
import com.jubensha.store.dm.vo.DmVO;
import com.jubensha.store.script.enums.ScriptCategory;
import com.jubensha.store.user.entity.SysRole;
import com.jubensha.store.user.entity.SysUser;
import com.jubensha.store.user.entity.SysUserRole;
import com.jubensha.store.user.mapper.SysRoleMapper;
import com.jubensha.store.user.mapper.SysUserMapper;
import com.jubensha.store.user.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DM 档案服务。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DmServiceImpl implements DmService {

    private final DmProfileMapper dmProfileMapper;
    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final DmScheduleService dmScheduleService;

    public PageResult<DmVO> page(DmQueryDTO query) {
        LambdaQueryWrapper<DmProfile> wrapper = Wrappers.<DmProfile>lambdaQuery()
                .eq(query.getLevel() != null && !query.getLevel().isBlank(), DmProfile::getLevel,
                        query.getLevel() == null ? null : DmLevel.valueOf(query.getLevel().toUpperCase()))
                .eq(query.getWorkStatus() != null && !query.getWorkStatus().isBlank(), DmProfile::getWorkStatus,
                        query.getWorkStatus() == null ? null
                                : DmWorkStatus.valueOf(query.getWorkStatus().toUpperCase()))
                .like(query.getGenre() != null && !query.getGenre().isBlank(), DmProfile::getGoodGenres,
                        query.getGenre())
                .and(query.getKeyword() != null && !query.getKeyword().isBlank(),
                        w -> w.like(DmProfile::getStageName, query.getKeyword())
                                .or().like(DmProfile::getDmNo, query.getKeyword())
                                .or().like(DmProfile::getIntro, query.getKeyword()))
                .orderByDesc(DmProfile::getRating);
        Page<DmProfile> page = dmProfileMapper.selectPage(query.toPage(DmProfile.class, "rating"), wrapper);
        return PageResult.of(page, this::toVo);
    }

    public DmDetailVO detail(Long id, boolean withSchedule) {
        DmProfile dm = dmScheduleService.requireDm(id);
        DmDetailVO vo = new DmDetailVO();
        org.springframework.beans.BeanUtils.copyProperties(toVo(dm), vo);
        if (withSchedule) {
            vo.setUpcomingSchedules(dmScheduleService.range(id, LocalDate.now(),
                    LocalDate.now().plusDays(14)));
        }
        return vo;
    }

    public DmProfile findByUserId(Long userId) {
        return dmProfileMapper.selectOne(Wrappers.<DmProfile>lambdaQuery()
                .eq(DmProfile::getUserId, userId).last("limit 1"));
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(DmSaveDTO dto) {
        SysUser user;
        if (dto.getUsername() != null && !dto.getUsername().isBlank()) {
            Long exists = sysUserMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                    .eq(SysUser::getUsername, dto.getUsername()));
            if (exists != null && exists > 0) {
                throw new BizException(ErrorCode.USERNAME_EXISTS);
            }
            user = new SysUser();
            user.setUsername(dto.getUsername());
            user.setPassword(passwordEncoder.encode(
                    dto.getPassword() == null || dto.getPassword().isBlank() ? "123456" : dto.getPassword()));
            user.setNickname(dto.getStageName());
            user.setRealName(dto.getStageName());
            user.setPhone(dto.getPhone());
            user.setGender(dto.getGender() == null ? 0 : dto.getGender());
            user.setStatus(1);
            sysUserMapper.insert(user);

            SysRole dmRole = sysRoleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                    .eq(SysRole::getCode, "DM").last("limit 1"));
            if (dmRole != null) {
                SysUserRole relation = new SysUserRole();
                relation.setUserId(user.getId());
                relation.setRoleId(dmRole.getId());
                sysUserRoleMapper.insert(relation);
            }
        } else {
            throw new BizException(ErrorCode.PARAM_ERROR, "新增 DM 必须同时创建登录账号");
        }

        DmProfile profile = new DmProfile();
        profile.setUserId(user.getId());
        profile.setDmNo(dto.getDmNo() == null || dto.getDmNo().isBlank()
                ? "DM" + String.format("%03d", user.getId()) : dto.getDmNo());
        applyDto(profile, dto);
        profile.setRating(new BigDecimal("5.00"));
        profile.setRatingCount(0);
        profile.setTotalSessions(0);
        profile.setTotalPlayers(0);
        profile.setGoodRate(new BigDecimal("100.00"));
        dmProfileMapper.insert(profile);
        return profile.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, DmSaveDTO dto) {
        DmProfile profile = dmScheduleService.requireDm(id);
        applyDto(profile, dto);
        dmProfileMapper.updateById(profile);
    }

    private void applyDto(DmProfile profile, DmSaveDTO dto) {
        profile.setStageName(dto.getStageName());
        profile.setPhone(dto.getPhone());
        profile.setAvatar(dto.getAvatar());
        if (dto.getGender() != null) {
            profile.setGender(dto.getGender());
        }
        profile.setLevel(dto.getLevel() == null ? DmLevel.JUNIOR
                : DmLevel.valueOf(dto.getLevel().toUpperCase()));
        profile.setGoodGenres(dto.getGoodGenres() == null ? null : String.join(",", dto.getGoodGenres()));
        profile.setIntro(dto.getIntro());
        profile.setSessionPrice(dto.getSessionPrice());
        profile.setRestMinutes(dto.getRestMinutes());
        profile.setWorkStatus(dto.getWorkStatus() == null ? DmWorkStatus.ON_DUTY
                : DmWorkStatus.valueOf(dto.getWorkStatus().toUpperCase()));
        profile.setEntryDate(dto.getEntryDate() == null ? LocalDate.now() : dto.getEntryDate());
    }

    /** 场次结束后回写 DM 统计 */
    @Transactional(rollbackFor = Exception.class)
    public void increaseSession(Long dmId, int players) {
        if (dmId == null) {
            return;
        }
        DmProfile profile = dmProfileMapper.selectById(dmId);
        if (profile == null) {
            return;
        }
        profile.setTotalSessions((profile.getTotalSessions() == null ? 0 : profile.getTotalSessions()) + 1);
        profile.setTotalPlayers((profile.getTotalPlayers() == null ? 0 : profile.getTotalPlayers()) + players);
        dmProfileMapper.updateById(profile);
    }

    /** 评价后刷新 DM 评分与好评率 */
    @Transactional(rollbackFor = Exception.class)
    public void refreshRating(Long dmId, BigDecimal avgScore, int count, BigDecimal goodRate) {
        if (dmId == null) {
            return;
        }
        DmProfile profile = dmProfileMapper.selectById(dmId);
        if (profile == null) {
            return;
        }
        profile.setRating(avgScore);
        profile.setRatingCount(count);
        profile.setGoodRate(goodRate);
        dmProfileMapper.updateById(profile);
    }

    private DmVO toVo(DmProfile dm) {
        DmVO vo = new DmVO();
        vo.setId(dm.getId());
        vo.setUserId(dm.getUserId());
        vo.setDmNo(dm.getDmNo());
        vo.setStageName(dm.getStageName());
        vo.setAvatar(dm.getAvatar());
        vo.setPhone(canSeeFullPhone() ? dm.getPhone() : maskPhone(dm.getPhone()));
        vo.setGender(dm.getGender());
        vo.setIntro(dm.getIntro());
        vo.setSessionPrice(dm.getSessionPrice());
        vo.setRating(dm.getRating());
        vo.setRatingCount(dm.getRatingCount());
        vo.setTotalSessions(dm.getTotalSessions());
        vo.setTotalPlayers(dm.getTotalPlayers());
        vo.setGoodRate(dm.getGoodRate());
        vo.setRestMinutes(dm.getRestMinutes());
        vo.setEntryDate(dm.getEntryDate());
        if (dm.getLevel() != null) {
            vo.setLevel(dm.getLevel().getCode());
            vo.setLevelLabel(dm.getLevel().getLabel());
        }
        if (dm.getWorkStatus() != null) {
            vo.setWorkStatus(dm.getWorkStatus().getCode());
            vo.setWorkStatusLabel(dm.getWorkStatus().getLabel());
        }
        List<String> genres = JsonUtils.parseStringList(dm.getGoodGenres());
        vo.setGoodGenres(genres);
        List<String> labels = new ArrayList<>();
        for (String genre : genres) {
            ScriptCategory category = ScriptCategory.of(genre);
            labels.add(category == null ? genre : category.getLabel());
        }
        vo.setGoodGenreLabels(labels);
        return vo;
    }

    /** 手机号脱敏：138****8888。DM 列表/详情是匿名可访问的公开接口，不能返回完整号码。 */
    private static String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    /** 只有拥有 dm:view 的管理端用户（管理员/店长）才看得到完整手机号，其余一律脱敏 */
    private static boolean canSeeFullPhone() {
        return SecurityUtils.getLoginUserOptional()
                .map(u -> u.hasPermission("dm:view") || u.isAdmin() || u.hasRole("MANAGER"))
                .orElse(false);
    }
}
