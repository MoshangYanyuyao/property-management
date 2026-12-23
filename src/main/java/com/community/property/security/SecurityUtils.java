package com.community.property.security;

import com.community.property.common.BusinessException;
import com.community.property.common.ErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 当前登录人工具
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static LoginUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser loginUser)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return loginUser;
    }

    public static LoginUser currentUserOrNull() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof LoginUser loginUser) {
            return loginUser;
        }
        return null;
    }

    public static Long currentUserId() {
        return currentUser().getId();
    }

    public static Long currentOwnerId() {
        return currentUser().getOwnerId();
    }

    public static boolean isOwner() {
        LoginUser loginUser = currentUserOrNull();
        return loginUser != null && loginUser.hasRole("OWNER") && !loginUser.hasRole("ADMIN");
    }

    public static boolean hasRole(String roleCode) {
        LoginUser loginUser = currentUserOrNull();
        return loginUser != null && loginUser.hasRole(roleCode);
    }

    /** 仅客服/前台身份（不含管理员、财务）：只能查看自己经手的收款与收据 */
    public static boolean isServiceOnly() {
        LoginUser loginUser = currentUserOrNull();
        return loginUser != null && loginUser.hasRole("SERVICE")
                && !loginUser.hasRole("ADMIN") && !loginUser.hasRole("FINANCE");
    }
}
