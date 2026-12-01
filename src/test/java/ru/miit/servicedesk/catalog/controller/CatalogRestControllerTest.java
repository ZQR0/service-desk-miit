package ru.miit.servicedesk.catalog.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ru.miit.servicedesk.catalog.dto.CatalogItemDto;
import ru.miit.servicedesk.catalog.dto.CatalogItemRequest;
import ru.miit.servicedesk.catalog.service.CatalogService;
import ru.miit.servicedesk.common.ApiExceptionHandler;

class CatalogRestControllerTest {
    private CatalogService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = org.mockito.Mockito.mock(CatalogService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new CatalogRestController(service))
                .setControllerAdvice(new ApiExceptionHandler()).build();
    }

    @Test
    void createReturnsLocationAndDto() throws Exception {
        CatalogItemRequest request = new CatalogItemRequest("Wi-Fi", "Network", 24);
        when(service.create(request)).thenReturn(new CatalogItemDto(9L, "Wi-Fi", "Network", 24, true));

        mockMvc.perform(post("/api/v1/catalog").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Wi-Fi\",\"description\":\"Network\",\"deadlineHours\":24}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/catalog/9"))
                .andExpect(jsonPath("$.id").value(9));
    }

    @Test
    void rejectsBlankNameAndNonPositiveDeadline() throws Exception {
        mockMvc.perform(post("/api/v1/catalog").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \",\"deadlineHours\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.deadlineHours").exists());
    }
}
