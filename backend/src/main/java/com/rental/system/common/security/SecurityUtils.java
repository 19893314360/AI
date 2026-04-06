package com.rental.system.common.security;

import com.rental.system.common.exception.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static LoginUser getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser loginUser)) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        return loginUser;
    }

    public static boolean isCurrentUserAdmin() {
        return "ADMIN".equals(getCurrentUser().role());
    }

    public static boolean isCurrentUserLandlord() {
        return "LANDLORD".equals(getCurrentUser().role());
    }

    public static void requireAdmin() {
        if (!isCurrentUserAdmin()) {
            throw new BusinessException(403, "当前账号无权执行该操作");
        }
    }
}
