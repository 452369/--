package com.jubensha.store.common.security;

import com.jubensha.store.common.constant.SecurityConstants;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * 当前登录用户工具。Controller 通过 @CurrentUser 注入，Service 通过该工具获取操作人。
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<LoginUser> getLoginUserOptional() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser loginUser)) {
            return Optional.empty();
        }
        return Optional.of(loginUser);
    }

    /** 必须登录，否则抛 40100 */
    public static LoginUser getLoginUser() {
        return getLoginUserOptional().orElseThrow(() -> new BizException(ErrorCode.UNAUTHORIZED));
    }

    public static Long getUserIdOrNull() {
        return getLoginUserOptional().map(LoginUser::getUserId).orElse(null);
    }

    public static Long getUserId() {
        return getLoginUser().getUserId();
    }

    public static String getUsername() {
        return getLoginUserOptional().map(LoginUser::getUsername).orElse("anonymous");
    }

    public static boolean isLogin() {
        return getLoginUserOptional().isPresent();
    }

    public static boolean hasRole(String role) {
        return getLoginUserOptional().map(u -> u.hasRole(role)).orElse(false);
    }

    public static boolean isAdminOrManager() {
        return hasRole(SecurityConstants.ROLE_ADMIN) || hasRole(SecurityConstants.ROLE_MANAGER);
    }

    /**
     * 校验资源归属：非管理员且不是资源所有者时抛出越权异常。
     *
     * @param ownerUserId 资源所有者用户 ID
     */
    public static void assertSelfOrAdmin(Long ownerUserId) {
        LoginUser user = getLoginUser();
        if (user.isAdmin()) {
            return;
        }
        if (ownerUserId == null || !ownerUserId.equals(user.getUserId())) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }
}
