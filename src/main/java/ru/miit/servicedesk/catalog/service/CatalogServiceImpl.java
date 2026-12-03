package ru.miit.servicedesk.catalog.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.dao.DataIntegrityViolationException;
import ru.miit.servicedesk.catalog.dto.CatalogItemDto;
import ru.miit.servicedesk.catalog.dto.CatalogItemRequest;
import ru.miit.servicedesk.catalog.entity.ServiceCatalogEntity;
import ru.miit.servicedesk.catalog.mapper.CatalogItemMapper;
import ru.miit.servicedesk.catalog.repository.ServiceCatalogRepository;
import ru.miit.servicedesk.common.ConflictException;
import ru.miit.servicedesk.common.NotFoundException;
import ru.miit.servicedesk.security.CurrentUser;

@Service
@Transactional(readOnly = true)
public class CatalogServiceImpl implements CatalogService {
    private final ServiceCatalogRepository repository;
    private final CurrentUser currentUser;

    public CatalogServiceImpl(ServiceCatalogRepository repository, CurrentUser currentUser) {
        this.repository = repository;
        this.currentUser = currentUser;
    }

    @Override
    public Page<CatalogItemDto> find(String query, boolean includeInactive, Pageable pageable) {
        String normalized = query == null ? "" : query.trim();
        boolean mayIncludeInactive = includeInactive && "ADMIN".equals(currentUser.role());
        Page<ServiceCatalogEntity> page = mayIncludeInactive
                ? repository.findByNameServiceContainingIgnoreCase(normalized, pageable)
                : repository.findByNameServiceContainingIgnoreCaseAndActiveTrue(normalized, pageable);
        return page.map(CatalogItemMapper::toDto);
    }

    @Override
    public CatalogItemDto getById(Long id) {
        return CatalogItemMapper.toDto(repository.findByIdAndActiveTrue(id).orElseThrow(() -> notFound(id)));
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public CatalogItemDto create(CatalogItemRequest request) {
        String name = request.name().trim();
        if (repository.existsByNameServiceIgnoreCase(name)) {
            throw duplicate();
        }
        ServiceCatalogEntity entity = new ServiceCatalogEntity();
        apply(entity, request, name);
        entity.setActive(true);
        try {
            return CatalogItemMapper.toDto(repository.saveAndFlush(entity));
        } catch (DataIntegrityViolationException exception) {
            throw duplicate();
        }
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public CatalogItemDto update(Long id, CatalogItemRequest request) {
        ServiceCatalogEntity entity = repository.findById(id).orElseThrow(() -> notFound(id));
        String name = request.name().trim();
        if (repository.existsByNameServiceIgnoreCaseAndIdNot(name, id)) {
            throw duplicate();
        }
        apply(entity, request, name);
        try {
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw duplicate();
        }
        return CatalogItemMapper.toDto(entity);
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deactivate(Long id) {
        repository.findById(id).orElseThrow(() -> notFound(id)).setActive(false);
    }

    private void apply(ServiceCatalogEntity entity, CatalogItemRequest request, String name) {
        entity.setNameService(name);
        entity.setDescription(request.description());
        entity.setDeadline(request.deadlineHours());
    }

    private NotFoundException notFound(Long id) {
        return new NotFoundException("Catalog item not found: " + id);
    }

    private ConflictException duplicate() {
        return new ConflictException("SERVICE_NAME_EXISTS", "Service name already exists");
    }
}
