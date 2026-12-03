package ru.miit.servicedesk;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.miit.servicedesk.catalog.controller.AdminCatalogPageController;
import ru.miit.servicedesk.catalog.controller.CatalogPageController;
import ru.miit.servicedesk.catalog.service.CatalogService;
import ru.miit.servicedesk.requests.controller.AdminAudiencePageController;
import ru.miit.servicedesk.requests.controller.RequestPageController;
import ru.miit.servicedesk.requests.dto.CreateRequestRequest;
import ru.miit.servicedesk.requests.dto.RequestDto;
import ru.miit.servicedesk.requests.service.AudienceService;
import ru.miit.servicedesk.requests.service.RequestService;
import ru.miit.servicedesk.security.JsonAccessDeniedHandler;
import ru.miit.servicedesk.security.JsonAuthenticationEntryPoint;
import ru.miit.servicedesk.security.LoginPageController;
import ru.miit.servicedesk.security.PrincipalRefreshFilter;
import ru.miit.servicedesk.security.SecurityConfig;
import ru.miit.servicedesk.security.CurrentUser;
import ru.miit.servicedesk.users.UserPageController;
import ru.miit.servicedesk.users.UserRepository;
import ru.miit.servicedesk.users.UserService;
import ru.miit.servicedesk.web.HomeController;
import ru.miit.servicedesk.web.NavigationModelAdvice;
import ru.miit.servicedesk.web.ProfilePageController;

@WebMvcTest(controllers = {LoginPageController.class, HomeController.class, ProfilePageController.class,
        CatalogPageController.class, RequestPageController.class, UserPageController.class,
        AdminCatalogPageController.class, AdminAudiencePageController.class})
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class, JsonAccessDeniedHandler.class,
        PrincipalRefreshFilter.class, NavigationModelAdvice.class})
class MvpApplicationTest {
    @Autowired MockMvc mockMvc;
    @MockitoBean RequestService requests;
    @MockitoBean CatalogService catalog;
    @MockitoBean AudienceService audiences;
    @MockitoBean UserService users;
    @MockitoBean UserRepository userRepository;
    @MockitoBean CurrentUser currentUser;

    @BeforeEach
    void defaults() {
        when(requests.findVisible(any())).thenReturn(new PageImpl<>(List.of()));
        when(catalog.find(any(), any(Boolean.class), any())).thenReturn(new PageImpl<>(List.of()));
        when(audiences.find(any(), any(Boolean.class), any())).thenReturn(new PageImpl<>(List.of()));
    }

    @Test
    void loginIsPublicAndApplicationPagesRequireAuthentication() throws Exception {
        mockMvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("login"));
        mockMvc.perform(get("/requests")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void authenticatedUserCanRenderUnifiedRequestAndCatalogPages() throws Exception {
        mockMvc.perform(get("/requests").with(user("teacher").roles("TEACHER")))
                .andExpect(status().isOk()).andExpect(view().name("requests/list"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Сервис-деск")));
        mockMvc.perform(get("/catalog").with(user("teacher").roles("TEACHER")))
                .andExpect(status().isOk()).andExpect(view().name("catalog/list"));
    }

    @Test
    void roleGuardAllowsAdmin() throws Exception {
        mockMvc.perform(get("/admin").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(view().name("admin/index"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "DEPARTMENT_HEAD", "DEPARTMENT_STAFF", "DUTY_OFFICER"})
    void roleGuardRejectsEveryNonAdminRole(String role) throws Exception {
        mockMvc.perform(get("/admin").with(user("non-admin").roles(role)))
                .andExpect(status().isForbidden());
    }

    @Test
    void createRequestRequiresCsrfAndNeverAcceptsAuthorId() throws Exception {
        mockMvc.perform(post("/requests").with(user("teacher").roles("TEACHER"))
                        .param("audienceId", "2").param("serviceId", "3").param("description", "Нет сети"))
                .andExpect(status().isForbidden());
        when(requests.create(new CreateRequestRequest(2L, 3L, "Нет сети"))).thenReturn(dto());
        mockMvc.perform(post("/requests").with(user("teacher").roles("TEACHER")).with(csrf())
                        .param("audienceId", "2").param("serviceId", "3")
                        .param("description", "Нет сети").param("authorId", "999"))
                .andExpect(status().is3xxRedirection());
    }

    private static RequestDto dto() {
        return new RequestDto(41L, null, 2L, "А-101", 3L, "Wi-Fi", "PENDING_HEAD", "Нет сети",
                null, null, OffsetDateTime.parse("2026-12-01T10:00:00Z"),
                OffsetDateTime.parse("2026-12-02T10:00:00Z"), null, null, 0);
    }
}
