package ru.miit.servicedesk.requests.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateRequestRequest(
    @NotNull Long audienceId,
    @NotNull Long serviceId,
    @NotBlank @Size(max = 4000) String description
) {
}
