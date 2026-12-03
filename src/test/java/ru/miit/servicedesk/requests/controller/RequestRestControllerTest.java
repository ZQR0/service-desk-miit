package ru.miit.servicedesk.requests.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import ru.miit.servicedesk.common.ApiExceptionHandler;
import ru.miit.servicedesk.requests.dto.CreateRequestRequest;
import ru.miit.servicedesk.requests.dto.RequestDto;
import ru.miit.servicedesk.requests.service.RequestService;

class RequestRestControllerTest {
    private RequestService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = org.mockito.Mockito.mock(RequestService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new RequestRestController(service))
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .setControllerAdvice(new ApiExceptionHandler()).build();
    }

    @Test
    void createReturns201AndLocation() throws Exception {
        CreateRequestRequest input = new CreateRequestRequest(2L, 3L, "Нет сети");
        when(service.create(input)).thenReturn(dto(41L));

        mockMvc.perform(post("/api/v1/requests").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"audienceId\":2,\"serviceId\":3,\"description\":\"Нет сети\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/requests/41"))
                .andExpect(jsonPath("$.id").value(41));
    }

    @Test
    void listReturnsStablePageEnvelope() throws Exception {
        var pageable = PageRequest.of(0, 20, org.springframework.data.domain.Sort.by("id").ascending());
        when(service.findVisible(pageable)).thenReturn(new PageImpl<>(List.of(dto(41L)), pageable, 1));

        mockMvc.perform(get("/api/v1/requests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(41))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void createRejectsMissingReferencesAndBlankDescription() throws Exception {
        mockMvc.perform(post("/api/v1/requests").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.audienceId").exists())
                .andExpect(jsonPath("$.fieldErrors.serviceId").exists())
                .andExpect(jsonPath("$.fieldErrors.description").exists());
    }

    private static RequestDto dto(Long id) {
        return new RequestDto(id, null, 2L, "А-101", 3L, "Сеть", "PENDING_HEAD", "Нет сети",
                null, null, OffsetDateTime.parse("2026-12-01T10:00:00Z"),
                OffsetDateTime.parse("2026-12-02T10:00:00Z"), null, null, 0);
    }
}
