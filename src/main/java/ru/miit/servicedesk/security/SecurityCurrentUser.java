package ru.miit.servicedesk.security;

import java.util.Optional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SecurityCurrentUser implements CurrentUser {
    @Override public Long id() { return principal().id(); }
    @Override public String login() { return principal().username(); }
    @Override public String role() { return principal().role(); }
    @Override public Optional<Long> departmentId() { return Optional.ofNullable(principal().departmentId()); }

    private AuthenticatedUser principal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            throw new AccessDeniedException("Authentication is required");
        }
        return user;
    }
}
