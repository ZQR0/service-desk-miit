package ru.miit.servicedesk.requests.mapper;

import ru.miit.servicedesk.requests.dto.RequestDto;
import ru.miit.servicedesk.requests.dto.RequestHistoryDto;
import ru.miit.servicedesk.requests.entity.RequestEntity;
import ru.miit.servicedesk.requests.entity.RequestStatusHistoryEntity;
import ru.miit.servicedesk.users.mapper.UserMapper;

public final class RequestMapper {
    private RequestMapper() {
    }

    public static RequestDto toDto(RequestEntity value) {
        return new RequestDto(
                value.getId(),
                UserMapper.toSummary(value.getAuthor()),
                value.getAudience().getId(),
                value.getAudience().getNumber(),
                value.getService().getId(),
                value.getService().getNameService(),
                value.getStatus().getName(),
                value.getDescription(),
                UserMapper.toSummary(value.getApprover()),
                UserMapper.toSummary(value.getExecutor()),
                value.getCreatedAt(),
                value.getDueAt(),
                value.getApproved(),
                value.getRejectReason(),
                value.getVersion()
        );
    }

    public static RequestHistoryDto toHistoryDto(RequestStatusHistoryEntity value) {
        return new RequestHistoryDto(
                value.getId(),
                value.getFromStatus() == null ? null : value.getFromStatus().getName(),
                value.getToStatus().getName(),
                UserMapper.toSummary(value.getChangedBy()),
                value.getChangedAt(),
                value.getReason()
        );
    }
}
