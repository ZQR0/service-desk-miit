package ru.miit.servicedesk.security;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthRestController {
    private final CurrentUser currentUser;

    public AuthRestController(CurrentUser currentUser) {
        this.currentUser = currentUser;
    }

    @GetMapping("/me")
    AuthenticatedUserDto me() {
        return new AuthenticatedUserDto(
                currentUser.id(), currentUser.login(), currentUser.role(),
                currentUser.departmentId().orElse(null)
        );
    }

    @GetMapping("/csrf")
    CsrfTokenDto csrf(CsrfToken token) {
        return new CsrfTokenDto(token.getHeaderName(), token.getParameterName(), token.getToken());
    }

    public record AuthenticatedUserDto(Long id, String login, String role, Long departmentId) {
    }

    public record CsrfTokenDto(String headerName, String parameterName, String token) {
    }
}
