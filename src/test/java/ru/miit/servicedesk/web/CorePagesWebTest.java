package ru.miit.servicedesk.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import ru.miit.servicedesk.catalog.controller.CatalogPageController;
import ru.miit.servicedesk.catalog.dto.CatalogItemDto;
import ru.miit.servicedesk.catalog.service.CatalogService;
import ru.miit.servicedesk.security.CurrentUser;
import ru.miit.servicedesk.users.UserService;
import ru.miit.servicedesk.users.dto.ChangeOwnPasswordRequest;
import ru.miit.servicedesk.users.dto.UserDto;

class CorePagesWebTest {
    UserService users;
    CatalogService catalog;
    CurrentUser currentUser;
    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        users = org.mockito.Mockito.mock(UserService.class);
        catalog = org.mockito.Mockito.mock(CatalogService.class);
        currentUser = org.mockito.Mockito.mock(CurrentUser.class);
        when(currentUser.id()).thenReturn(7L);
        mockMvc = MockMvcBuilders.standaloneSetup(
                new HomeController(), new ProfilePageController(users, currentUser),
                new CatalogPageController(catalog))
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();
    }

    @Test
    void rootRedirectsToRequests() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/requests"));
    }

    @Test
    void profileRendersCurrentUser() throws Exception {
        when(users.getCurrent(7L)).thenReturn(new UserDto(7L, "teacher", "Иван", "Иванов", null,
                (short) 1, "TEACHER", 2L, "Кафедра"));
        mockMvc.perform(get("/profile"))
                .andExpect(status().isOk())
                .andExpect(view().name("profile/view"))
                .andExpect(model().attributeExists("user"));
    }

    @Test
    void passwordValidationStaysOnFormAndSuccessRedirects() throws Exception {
        mockMvc.perform(post("/profile/password").param("currentPassword", "")
                        .param("newPassword", "short"))
                .andExpect(status().isOk())
                .andExpect(view().name("profile/password"))
                .andExpect(model().attributeHasFieldErrors("form", "currentPassword", "newPassword"));

        mockMvc.perform(post("/profile/password").param("currentPassword", "old-password")
                        .param("newPassword", "new-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?passwordChanged"))
                .andExpect(flash().attributeExists("message"));
        verify(users).changeOwnPassword(7L, new ChangeOwnPasswordRequest("old-password", "new-password"));
    }

    @Test
    void catalogPreservesQueryAndShowsOnlyActiveItems() throws Exception {
        when(catalog.find(org.mockito.Mockito.eq("wifi"), org.mockito.Mockito.eq(false), any()))
                .thenReturn(new PageImpl<>(List.of(new CatalogItemDto(1L, "Wi-Fi", "Сеть", 24, true))));
        mockMvc.perform(get("/catalog").param("query", "wifi"))
                .andExpect(status().isOk())
                .andExpect(view().name("catalog/list"))
                .andExpect(model().attribute("query", "wifi"))
                .andExpect(model().attributeExists("items"));
    }
}
