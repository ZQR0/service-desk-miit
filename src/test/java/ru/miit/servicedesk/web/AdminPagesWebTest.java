package ru.miit.servicedesk.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ru.miit.servicedesk.catalog.controller.AdminCatalogPageController;
import ru.miit.servicedesk.catalog.service.CatalogService;
import ru.miit.servicedesk.requests.controller.AdminAudiencePageController;
import ru.miit.servicedesk.requests.service.AudienceService;
import ru.miit.servicedesk.users.UserPageController;
import ru.miit.servicedesk.users.UserService;

class AdminPagesWebTest {
    UserService users;
    CatalogService catalog;
    AudienceService audiences;
    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        users = org.mockito.Mockito.mock(UserService.class);
        catalog = org.mockito.Mockito.mock(CatalogService.class);
        audiences = org.mockito.Mockito.mock(AudienceService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new UserPageController(users),
                        new AdminCatalogPageController(catalog), new AdminAudiencePageController(audiences))
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver()).build();
    }

    @Test
    void everyAdminControllerHasClassLevelRoleGuard() {
        assertGuard(UserPageController.class);
        assertGuard(AdminCatalogPageController.class);
        assertGuard(AdminAudiencePageController.class);
    }

    @Test
    void userListAndNewFormContainRequiredReferences() throws Exception {
        when(users.find(any(), any(), any(), any())).thenReturn(new PageImpl<>(List.of()));
        when(users.listRoles()).thenReturn(List.of());
        when(users.listDepartments()).thenReturn(List.of());
        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isOk()).andExpect(view().name("admin/users/list"))
                .andExpect(model().attributeExists("users", "roles", "departments"));
        mockMvc.perform(get("/admin/users/new"))
                .andExpect(status().isOk()).andExpect(view().name("admin/users/form"))
                .andExpect(model().attributeExists("form", "roles", "departments"));
    }

    @Test
    void catalogDeactivateUsesPostAndRedirects() throws Exception {
        mockMvc.perform(post("/admin/catalog/3/deactivate"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/admin/catalog"));
        verify(catalog).deactivate(3L);
    }

    @Test
    void audienceValidationRedisplaysForm() throws Exception {
        mockMvc.perform(post("/admin/audiences").param("number", " "))
                .andExpect(status().isOk()).andExpect(view().name("admin/audiences/form"))
                .andExpect(model().attributeHasFieldErrors("form", "number"));
    }

    private static void assertGuard(Class<?> type) {
        PreAuthorize annotation = type.getAnnotation(PreAuthorize.class);
        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEqualTo("hasRole('ADMIN')");
    }
}
