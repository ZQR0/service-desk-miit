package ru.miit.servicedesk.requests.dto;

import java.time.OffsetDateTime;
import ru.miit.servicedesk.users.dto.UserSummaryDto;

public record RequestHistoryDto(
        Long id,
        String fromStatus,
        String toStatus,
        UserSummaryDto changedBy,
        OffsetDateTime changedAt,
        String reason
) {
}
