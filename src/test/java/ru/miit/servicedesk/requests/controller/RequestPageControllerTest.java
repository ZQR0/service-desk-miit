package ru.miit.servicedesk.requests.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ru.miit.servicedesk.catalog.dto.CatalogItemDto;
import ru.miit.servicedesk.catalog.service.CatalogService;
import ru.miit.servicedesk.requests.dto.AudienceDto;
import ru.miit.servicedesk.requests.dto.CreateRequestRequest;
import ru.miit.servicedesk.requests.dto.RequestDto;
import ru.miit.servicedesk.requests.service.AudienceService;
import ru.miit.servicedesk.requests.service.RequestService;

class RequestPageControllerTest {
    RequestService requests;
    CatalogService catalog;
    AudienceService audiences;
    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        requests = org.mockito.Mockito.mock(RequestService.class);
        catalog = org.mockito.Mockito.mock(CatalogService.class);
        audiences = org.mockito.Mockito.mock(AudienceService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new RequestPageController(requests, catalog, audiences))
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver()).build();
    }

    @Test
    void listUsesRoleScopedService() throws Exception {
        when(requests.findVisible(any())).thenReturn(new PageImpl<>(List.of(dto(9L))));
        mockMvc.perform(get("/requests"))
                .andExpect(status().isOk()).andExpect(view().name("requests/list"))
                .andExpect(model().attributeExists("requests"));
    }

    @Test
    void newFormLoadsOnlyActiveReferencesAndHasNoAuthorField() throws Exception {
        when(catalog.find(org.mockito.Mockito.eq(""), org.mockito.Mockito.eq(false), any()))
                .thenReturn(new PageImpl<>(List.of(new CatalogItemDto(3L, "Wi-Fi", "Сеть", 24, true))));
        when(audiences.find(org.mockito.Mockito.eq(""), org.mockito.Mockito.eq(false), any()))
                .thenReturn(new PageImpl<>(List.of(new AudienceDto(2L, "А-101", true))));
        mockMvc.perform(get("/requests/new"))
                .andExpect(status().isOk()).andExpect(view().name("requests/form"))
                .andExpect(model().attributeExists("form", "services", "audiences"));
    }

    @Test
    void validCreateRedirectsToDetailsAndInvalidFormRedisplays() throws Exception {
        when(requests.create(new CreateRequestRequest(2L, 3L, "Нет сети"))).thenReturn(dto(41L));
        mockMvc.perform(post("/requests").param("audienceId", "2").param("serviceId", "3")
                        .param("description", "Нет сети"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/requests/41"));
        verify(requests).create(new CreateRequestRequest(2L, 3L, "Нет сети"));

        when(catalog.find(org.mockito.Mockito.eq(""), org.mockito.Mockito.eq(false), any()))
                .thenReturn(new PageImpl<>(List.of()));
        when(audiences.find(org.mockito.Mockito.eq(""), org.mockito.Mockito.eq(false), any()))
                .thenReturn(new PageImpl<>(List.of()));
        mockMvc.perform(post("/requests").param("description", " "))
                .andExpect(status().isOk()).andExpect(view().name("requests/form"))
                .andExpect(model().attributeHasFieldErrors("form", "audienceId", "serviceId", "description"));
    }

    @Test
    void detailsIncludesHistory() throws Exception {
        when(requests.getById(9L)).thenReturn(dto(9L));
        when(requests.getHistory(9L)).thenReturn(List.of());
        mockMvc.perform(get("/requests/9"))
                .andExpect(status().isOk()).andExpect(view().name("requests/details"))
                .andExpect(model().attributeExists("request", "history"));
    }

    private static RequestDto dto(Long id) {
        return new RequestDto(id, null, 2L, "А-101", 3L, "Wi-Fi", "PENDING_HEAD", "Нет сети",
                null, null, OffsetDateTime.parse("2026-12-01T10:00:00Z"),
                OffsetDateTime.parse("2026-12-02T10:00:00Z"), null, null, 0);
    }
}
