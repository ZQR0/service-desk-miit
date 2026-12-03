package ru.miit.servicedesk.requests.dto;

import java.time.OffsetDateTime;
import ru.miit.servicedesk.users.dto.UserSummaryDto;

public record RequestDto(
        Long id,
        UserSummaryDto author,
        Long audienceId,
        String audienceNumber,
        Long serviceId,
        String serviceName,
        String status,
        String description,
        UserSummaryDto approver,
        UserSummaryDto executor,
        OffsetDateTime createdAt,
        OffsetDateTime dueAt,
        Boolean approved,
        String rejectReason,
        long version
) {
}
