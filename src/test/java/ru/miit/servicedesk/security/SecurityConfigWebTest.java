package ru.miit.servicedesk.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.miit.servicedesk.users.UserRepository;

@WebMvcTest(controllers = SecurityConfigWebTest.ProbeController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class,
        JsonAccessDeniedHandler.class, PrincipalRefreshFilter.class,
        SecurityConfigWebTest.ProbeController.class})
class SecurityConfigWebTest {
    @Autowired private MockMvc mockMvc;
    @MockitoBean private UserRepository userRepository;

    @Test
    void anonymousApiRequestReceivesJsonUnauthorized() throws Exception {
        mockMvc.perform(get("/api/probe"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
    }

    @Test
    void anonymousBrowserRequestRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/probe"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", "http://localhost/login"));
    }

    @Test
    void mutationWithoutCsrfIsForbidden() throws Exception {
        mockMvc.perform(post("/api/probe").with(user("teacher").roles("TEACHER")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void mutationWithCsrfSucceedsForAuthenticatedUser() throws Exception {
        mockMvc.perform(post("/api/probe")
                        .with(user("teacher").roles("TEACHER"))
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    void methodSecurityRejectsWrongRole() throws Exception {
        mockMvc.perform(post("/api/admin-probe")
                        .with(user("teacher").roles("TEACHER"))
                        .with(csrf()))
                .andExpect(status().isForbidden());
    }

    @RestController
    static class ProbeController {
        @GetMapping({"/api/probe", "/probe"})
        String getProbe() {
            return "ok";
        }

        @PostMapping("/api/probe")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        void mutate() {
        }

        @PostMapping("/api/admin-probe")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @PreAuthorize("hasRole('ADMIN')")
        void admin() {
        }
    }
}
