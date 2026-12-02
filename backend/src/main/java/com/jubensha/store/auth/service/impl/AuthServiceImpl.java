package com.jubensha.store.auth.service.impl;

import com.jubensha.store.auth.service.AuthService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.jubensha.store.auth.dto.LoginDTO;
import com.jubensha.store.auth.dto.PasswordUpdateDTO;
import com.jubensha.store.auth.dto.RegisterDTO;
import com.jubensha.store.auth.vo.CaptchaVO;
import com.jubensha.store.auth.vo.LoginVO;
import com.jubensha.store.auth.vo.UserInfoVO;
import com.jubensha.store.common.constant.RedisKeys;
import com.jubensha.store.common.constant.SecurityConstants;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.common.security.JwtTokenProvider;
import com.jubensha.store.common.security.LoginUser;
import com.jubensha.store.common.security.UserDetailsServiceImpl;
import com.jubensha.store.common.util.CaptchaGenerator;
import com.jubensha.store.dm.entity.DmProfile;
import com.jubensha.store.dm.mapper.DmProfileMapper;
import com.jubensha.store.marketing.service.CouponService;
import com.jubensha.store.member.entity.Member;
import com.jubensha.store.member.entity.MemberLevel;
import com.jubensha.store.member.mapper.MemberLevelMapper;
import com.jubensha.store.member.mapper.MemberMapper;
import com.jubensha.store.member.service.MemberService;
import com.jubensha.store.system.enums.MessageType;
import com.jubensha.store.system.service.MessageService;
import com.jubensha.store.user.entity.SysRole;
import com.jubensha.store.user.entity.SysUser;
import com.jubensha.store.user.entity.SysUserRole;
import com.jubensha.store.user.mapper.SysRoleMapper;
import com.jubensha.store.user.mapper.SysUserMapper;
import com.jubensha.store.user.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.jubensha.store.common.cache.KeyValueStore;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HexFormat;

/**
 * 认证服务：登录、注册、当前用户、退出、改密。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final int MAX_LOGIN_FAIL = 10;

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final UserDetailsServiceImpl userDetailsService;
    private final MemberService memberService;
    private final MemberMapper memberMapper;
    private final MemberLevelMapper memberLevelMapper;
    private final DmProfileMapper dmProfileMapper;
    private final CouponService couponService;
    private final MessageService messageService;
    private final KeyValueStore keyValueStore;

    /**
     * 登录：校验账号密码 -> 装配角色权限 -> 签发 JWT。
     */
    @Transactional(rollbackFor = Exception.class)
    public LoginVO login(LoginDTO dto) {
        String failKey = RedisKeys.loginFail(dto.getUsername());
        checkLoginLock(failKey);

        SysUser user = sysUserMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, dto.getUsername()).last("limit 1"));
        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            recordLoginFail(failKey);
            throw new BizException(ErrorCode.LOGIN_FAILED);
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        }
        clearLoginFail(failKey);

        LoginVO vo = buildSessionVO(user);
        updateLoginInfo(user);
        log.info("用户登录成功 userId={} username={}", user.getId(), user.getUsername());
        return vo;
    }

    /** 生成图形验证码：答案进 KV 存储 5 分钟，key 随机不可预测 */
    public CaptchaVO generateCaptcha() {
        CaptchaGenerator.Captcha captcha = CaptchaGenerator.generate();
        String key = java.util.UUID.randomUUID().toString().replace("-", "");
        keyValueStore.set(RedisKeys.captcha(key), captcha.code(), Duration.ofMinutes(5));
        CaptchaVO vo = new CaptchaVO();
        vo.setCaptchaKey(key);
        vo.setImage(captcha.imageBase64());
        return vo;
    }

    /** 校验图形验证码：通过后立即作废（一次性） */
    private void verifyCaptcha(String captchaKey, String captchaCode) {
        if (captchaKey == null || captchaKey.isBlank() || captchaCode == null || captchaCode.isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "请输入图形验证码");
        }
        String saved;
        try {
            saved = keyValueStore.get(RedisKeys.captcha(captchaKey)).orElse(null);
        } catch (Exception e) {
            log.warn("验证码存储不可用: {}", e.getMessage());
            saved = null;
        }
        keyValueStore.delete(RedisKeys.captcha(captchaKey));
        if (saved == null || !saved.equalsIgnoreCase(captchaCode.trim())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "图形验证码错误或已过期，请刷新后重试");
        }
    }

    /**
     * 玩家注册：建账号 -> 授予 PLAYER 角色 -> 开通会员 -> 发放新客券 -> 发送欢迎消息 -> 直接返回登录态。
     */
    @Transactional(rollbackFor = Exception.class)
    public LoginVO register(RegisterDTO dto) {
        verifyCaptcha(dto.getCaptchaKey(), dto.getCaptchaCode());
        Long exists = sysUserMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, dto.getUsername()));
        if (exists != null && exists > 0) {
            throw new BizException(ErrorCode.USERNAME_EXISTS);
        }
        // 手机号防重：昵称可以重，但一个手机号只允许绑定一个账号
        if (dto.getPhone() != null && !dto.getPhone().isBlank()) {
            Long phoneUsed = sysUserMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                    .eq(SysUser::getPhone, dto.getPhone()));
            if (phoneUsed != null && phoneUsed > 0) {
                throw new BizException(ErrorCode.PARAM_ERROR, "该手机号已注册过账号");
            }
        }
        SysUser user = new SysUser();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        // 昵称可选：不填默认用账号（与玩家端「选填」的交互一致）
        String nickname = dto.getNickname() == null || dto.getNickname().isBlank()
                ? dto.getUsername() : dto.getNickname().trim();
        user.setNickname(nickname);
        user.setPhone(dto.getPhone());
        user.setGender(0);
        user.setStatus(1);
        sysUserMapper.insert(user);

        SysRole playerRole = sysRoleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getCode, SecurityConstants.ROLE_PLAYER).last("limit 1"));
        if (playerRole != null) {
            SysUserRole userRole = new SysUserRole();
            userRole.setUserId(user.getId());
            userRole.setRoleId(playerRole.getId());
            sysUserRoleMapper.insert(userRole);
        }
        memberService.createForUser(user.getId(), nickname);
        couponService.issueNewCustomerCoupon(user.getId());
        messageService.send(user.getId(), MessageType.SYSTEM, "欢迎加入迷雾剧场",
                "完成首单即可获得积分，会员储值最高赠 25%，祝你玩得开心！", null);
        // 注册即登录：直接返回令牌，前端无需再手动登录一次
        LoginVO vo = buildSessionVO(user);
        log.info("玩家注册成功并自动登录 userId={} username={}", user.getId(), user.getUsername());
        return vo;
    }

    /** 装配登录态：加载角色权限 -> 签发 JWT -> 组装 VO（登录与注册共用） */
    private LoginVO buildSessionVO(SysUser user) {
        LoginUser loginUser = userDetailsService.loadUserById(user.getId());
        String token = jwtTokenProvider.generateToken(loginUser);

        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setAccessToken(token);   // 兼容保留：早期文档写作 accessToken
        vo.setTokenType("Bearer");
        vo.setExpiresIn(jwtTokenProvider.getExpireSeconds());
        vo.setUserId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setRoles(loginUser.getRoles());
        vo.setPermissions(loginUser.getPermissions());
        vo.setUserType(resolveUserType(loginUser.getRoles()));
        return vo;
    }

    /** 当前登录用户完整信息（含 DM / 会员扩展信息） */
    public UserInfoVO me(Long userId) {
        LoginUser loginUser = userDetailsService.loadUserById(userId);
        SysUser user = sysUserMapper.selectById(userId);
        UserInfoVO vo = new UserInfoVO();
        vo.setId(loginUser.getUserId());
        vo.setUserId(loginUser.getUserId());
        vo.setUsername(loginUser.getUsername());
        vo.setNickname(loginUser.getNickname());
        vo.setAvatar(loginUser.getAvatar());
        vo.setRoles(loginUser.getRoles());
        vo.setPermissions(loginUser.getPermissions());
        if (user != null) {
            vo.setRealName(user.getRealName());
            vo.setPhone(user.getPhone());
            vo.setEmail(user.getEmail());
            vo.setStatus(user.getStatus());
            vo.setGender(user.getGender());
            vo.setSignature(user.getSignature());
            if (user.getAvatar() != null) {
                vo.setAvatar(user.getAvatar());
            }
        }
        DmProfile dm = dmProfileMapper.selectOne(Wrappers.<DmProfile>lambdaQuery()
                .eq(DmProfile::getUserId, userId).last("limit 1"));
        if (dm != null) {
            vo.setDmId(dm.getId());
        }
        Member member = memberMapper.selectOne(Wrappers.<Member>lambdaQuery()
                .eq(Member::getUserId, userId).last("limit 1"));
        if (member != null) {
            vo.setMemberId(member.getId());
            vo.setMemberBalance(member.getBalance());
            vo.setMemberPoints(member.getPoints());
            MemberLevel level = memberLevelMapper.selectById(member.getLevelId());
            if (level != null) {
                vo.setMemberLevelName(level.getName());
            }
        }
        return vo;
    }

    /** 退出登录：把未过期的令牌写入黑名单，剩余有效期内不再可用 */
    public void logout(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        long remaining = jwtTokenProvider.getRemainingSeconds(token);
        if (remaining > 0) {
            try {
                String digest = HexFormat.of().formatHex(
                        MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
                keyValueStore.set(
                        SecurityConstants.TOKEN_BLACKLIST_PREFIX + digest,
                        "1", Duration.ofSeconds(remaining));
            } catch (Exception e) {
                // 撤销失败必须显式暴露，否则用户以为已登出但令牌仍可用
                throw new IllegalStateException("令牌撤销失败，请重试", e);
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void updatePassword(Long userId, PasswordUpdateDTO dto) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BizException(ErrorCode.OLD_PASSWORD_ERROR);
        }
        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        sysUserMapper.updateById(user);
        // 密码变更后旧令牌立即失效
        logout(null);
    }

    private String resolveUserType(java.util.Set<String> roles) {
        if (roles == null) {
            return "PLAYER";
        }
        for (String role : new String[]{"ADMIN", "MANAGER", "STAFF", "DM"}) {
            if (roles.contains(role)) {
                return role;
            }
        }
        return "PLAYER";
    }

    private void checkLoginLock(String key) {
        try {
            String value = keyValueStore.get(key).orElse(null);
            if (value != null && Integer.parseInt(value) >= MAX_LOGIN_FAIL) {
                throw new BizException(ErrorCode.TOO_MANY_REQUESTS, "登录失败次数过多，请 15 分钟后重试");
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception ignored) {
            // 键值存储不可用时不阻断登录
        }
    }

    private void recordLoginFail(String key) {
        try {
            keyValueStore.increment(key, Duration.ofMinutes(15));
        } catch (Exception ignored) {
        }
    }

    private void clearLoginFail(String key) {
        try {
            keyValueStore.delete(key);
        } catch (Exception ignored) {
        }
    }

    private void updateLoginInfo(SysUser user) {
        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setLastLoginAt(LocalDateTime.now());
        update.setLastLoginIp(com.jubensha.store.common.util.IpUtils.getClientIp(
                ((org.springframework.web.context.request.ServletRequestAttributes)
                        java.util.Objects.requireNonNull(org.springframework.web.context.request.RequestContextHolder
                                .getRequestAttributes(), "无请求上下文")).getRequest()));
        sysUserMapper.updateById(update);
    }
}
