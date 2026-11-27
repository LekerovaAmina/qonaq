package kz.qonaq.auth;

import kz.qonaq.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

/** То, что лежит в SecurityContext после проверки JWT. */
public record UserPrincipal(UUID id, Role role) {

    public static UserPrincipal current() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal p)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Нужно войти в аккаунт");
        }
        return p;
    }
}
