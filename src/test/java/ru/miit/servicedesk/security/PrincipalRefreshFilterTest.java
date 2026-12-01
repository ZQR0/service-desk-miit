package ru.miit.servicedesk.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.Optional;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import ru.miit.servicedesk.users.RoleEntity;
import ru.miit.servicedesk.users.UserEntity;
import ru.miit.servicedesk.users.UserRepository;

@ExtendWith(MockitoExtension.class)
class PrincipalRefreshFilterTest {
    @Mock private UserRepository repository;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void refreshesChangedRoleAndDepartmentBeforeContinuing() throws Exception {
        authenticate(new AuthenticatedUser(7L, "user", "hash", "TEACHER", 1L));
        when(repository.findDetailedById(7L)).thenReturn(Optional.of(user("user", "hash", "ADMIN", null)));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/auth/me");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter().doFilter(request, response, chain);

        AuthenticatedUser refreshed = (AuthenticatedUser) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        assertThat(refreshed.role()).isEqualTo("ADMIN");
        assertThat(refreshed.departmentId()).isNull();
        assertThat(chain.getRequest()).isSameAs(request);
    }

    @Test
    void invalidatesApiSessionWhenPasswordChanged() throws Exception {
        authenticate(new AuthenticatedUser(7L, "user", "old", "TEACHER", 1L));
        when(repository.findDetailedById(7L)).thenReturn(Optional.of(user("user", "new", "TEACHER", 1L)));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/auth/me");
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter().doFilter(request, response, new MockFilterChain());

        assertThat(session.isInvalid()).isTrue();
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("AUTHENTICATION_EXPIRED");
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void redirectsBrowserWhenCurrentUserWasDeleted() throws Exception {
        authenticate(new AuthenticatedUser(7L, "user", "hash", "TEACHER", 1L));
        when(repository.findDetailedById(7L)).thenReturn(Optional.empty());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/profile");
        request.setSession(new MockHttpSession());
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter().doFilter(request, response, new MockFilterChain());

        assertThat(response.getRedirectedUrl()).isEqualTo("/login?expired");
    }

    private PrincipalRefreshFilter filter() {
        return new PrincipalRefreshFilter(repository, new ObjectMapper().findAndRegisterModules());
    }

    private static void authenticate(AuthenticatedUser user) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(user, user.getPassword(), user.getAuthorities())
        );
    }

    private static UserEntity user(String login, String hash, String roleName, Long departmentId) {
        RoleEntity role = new RoleEntity();
        role.setNameRole(roleName);
        UserEntity user = new UserEntity();
        user.setId(7L);
        user.setLogin(login);
        user.setPasswordHash(hash);
        user.setRole(role);
        if (departmentId != null) {
            ru.miit.servicedesk.users.DepartmentEntity department = new ru.miit.servicedesk.users.DepartmentEntity();
            department.setId(departmentId);
            user.setDepartment(department);
        }
        return user;
    }
}
