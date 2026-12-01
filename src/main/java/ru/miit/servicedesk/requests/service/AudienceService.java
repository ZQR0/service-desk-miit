package ru.miit.servicedesk.requests.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ru.miit.servicedesk.requests.dto.AudienceDto;
import ru.miit.servicedesk.requests.dto.AudienceRequest;

public interface AudienceService {
    Page<AudienceDto> find(String query, boolean includeInactive, Pageable pageable);
    AudienceDto getById(Long id);
    AudienceDto create(AudienceRequest request);
    AudienceDto update(Long id, AudienceRequest request);
    void deactivate(Long id);
}
