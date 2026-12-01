package ru.miit.servicedesk.catalog.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ru.miit.servicedesk.catalog.dto.CatalogItemDto;
import ru.miit.servicedesk.catalog.dto.CatalogItemRequest;

public interface CatalogService {
    Page<CatalogItemDto> find(String query, boolean includeInactive, Pageable pageable);
    CatalogItemDto getById(Long id);
    CatalogItemDto create(CatalogItemRequest request);
    CatalogItemDto update(Long id, CatalogItemRequest request);
    void deactivate(Long id);
}
