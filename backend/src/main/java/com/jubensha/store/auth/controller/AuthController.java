package com.jubensha.store.auth.controller;

import com.jubensha.store.auth.dto.LoginDTO;
import com.jubensha.store.auth.dto.PasswordUpdateDTO;
import com.jubensha.store.auth.dto.RegisterDTO;
import com.jubensha.store.auth.service.AuthService;
import com.jubensha.store.auth.vo.CaptchaVO;
import com.jubensha.store.auth.vo.LoginVO;
import com.jubensha.store.auth.vo.UserInfoVO;
import com.jubensha.store.common.annotation.CurrentUser;
import com.jubensha.store.common.annotation.Idempotent;
import com.jubensha.store.common.annotation.OperLog;
import com.jubensha.store.common.annotation.RateLimit;
import com.jubensha.store.common.constant.SecurityConstants;
import com.jubensha.store.common.result.Result;
import com.jubensha.store.common.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口。
 */
@Tag(name = "认证", description = "登录、注册、当前用户、退出、改密")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "登录", description = "返回 JWT 令牌与角色权限；无需鉴权。连续失败 10 次锁定 15 分钟")
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return Result.success("登录成功", authService.login(dto));
    }

    @Operation(summary = "图形验证码", description = "注册防刷；答案 5 分钟有效、用后即废，无需鉴权")
    @GetMapping("/captcha")
    public Result<CaptchaVO> captcha() {
        return Result.success(authService.generateCaptcha());
    }

    @Operation(summary = "玩家注册", description = "注册成功自动开通会员、发放新客券并直接返回登录态；需图形验证码 + 幂等键 X-Idem-Key；同 IP 每小时最多 10 次")
    @PostMapping("/register")
    @Idempotent(prefix = "register")
    @RateLimit(prefix = "register", windowSeconds = 3600, maxCount = 10, message = "注册过于频繁，请一小时后再试")
    public Result<LoginVO> register(@Valid @RequestBody RegisterDTO dto) {
        return Result.success("注册成功", authService.register(dto));
    }

    @Operation(summary = "当前用户信息", description = "含角色、权限标识、会员与 DM 扩展信息")
    @GetMapping("/me")
    public Result<UserInfoVO> me(@CurrentUser LoginUser loginUser) {
        return Result.success(authService.me(loginUser.getUserId()));
    }

    @Operation(summary = "退出登录", description = "把未过期令牌加入黑名单")
    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader(value = SecurityConstants.TOKEN_HEADER, required = false) String header) {
        authService.logout(header == null ? null : header.replace(SecurityConstants.TOKEN_PREFIX, ""));
        return Result.success();
    }

    @Operation(summary = "修改密码")
    @PutMapping("/password")
    @OperLog(module = "认证", operation = "修改密码", saveParams = false)
    public Result<Void> updatePassword(@CurrentUser LoginUser loginUser,
                                       @Valid @RequestBody PasswordUpdateDTO dto) {
        authService.updatePassword(loginUser.getUserId(), dto);
        return Result.success();
    }
}
