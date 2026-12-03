package ru.miit.servicedesk.security;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import ru.miit.servicedesk.common.ApiError;
import ru.miit.servicedesk.users.UserEntity;
import ru.miit.servicedesk.users.UserRepository;

@Component
public class PrincipalRefreshFilter extends OncePerRequestFilter {
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public PrincipalRefreshFilter(UserRepository userRepository, ObjectMapper objectMapper) {
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser current)) {
            chain.doFilter(request, response);
            return;
        }

        UserEntity entity = userRepository.findDetailedById(current.id()).orElse(null);
        if (entity == null || !Objects.equals(entity.getPasswordHash(), current.password())) {
            expire(request, response);
            return;
        }

        Long departmentId = entity.getDepartment() == null ? null : entity.getDepartment().getId();
        String role = entity.getRole().getNameRole();
        if (!Objects.equals(entity.getLogin(), current.username())
                || !Objects.equals(role, current.role())
                || !Objects.equals(departmentId, current.departmentId())) {
            AuthenticatedUser refreshed = new AuthenticatedUser(
                    entity.getId(), entity.getLogin(), entity.getPasswordHash(), role, departmentId
            );
            UsernamePasswordAuthenticationToken refreshedAuthentication =
                    UsernamePasswordAuthenticationToken.authenticated(
                            refreshed, refreshed.getPassword(), refreshed.getAuthorities()
                    );
            refreshedAuthentication.setDetails(authentication.getDetails());
            SecurityContextHolder.getContext().setAuthentication(refreshedAuthentication);
        }
        chain.doFilter(request, response);
    }

    private void expire(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getOutputStream(), new ApiError(
                    "AUTHENTICATION_EXPIRED", "Authentication expired", Map.of(), Instant.now()
            ));
        } else {
            response.sendRedirect(request.getContextPath() + "/login?expired");
        }
    }
}
