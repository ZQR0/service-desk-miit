package ru.miit.servicedesk.requests.service;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ru.miit.servicedesk.requests.dto.CreateRequestRequest;
import ru.miit.servicedesk.requests.dto.RequestDto;
import ru.miit.servicedesk.requests.dto.RequestHistoryDto;

public interface RequestService {
    RequestDto create(CreateRequestRequest request);
    RequestDto getById(Long id);
    Page<RequestDto> findVisible(Pageable pageable);
    List<RequestHistoryDto> getHistory(Long id);
}
