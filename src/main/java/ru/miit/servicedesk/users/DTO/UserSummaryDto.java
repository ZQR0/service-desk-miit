package ru.miit.servicedesk.users.dto;

import jakarta.validation.constraints.NotNull;

public record UserSummaryDto(@NotNull Long id, String displayName) {
}
