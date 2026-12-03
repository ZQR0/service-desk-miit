package ru.miit.servicedesk.requests.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.dao.DataIntegrityViolationException;
import ru.miit.servicedesk.common.ConflictException;
import ru.miit.servicedesk.common.NotFoundException;
import ru.miit.servicedesk.requests.dto.AudienceDto;
import ru.miit.servicedesk.requests.dto.AudienceRequest;
import ru.miit.servicedesk.requests.entity.AudienceEntity;
import ru.miit.servicedesk.requests.repository.AudienceRepository;
import ru.miit.servicedesk.security.CurrentUser;

@Service
@Transactional(readOnly = true)
public class AudienceServiceImpl implements AudienceService{

    private final AudienceRepository audienceRepository;
    private final CurrentUser currentUser;

    public AudienceServiceImpl(AudienceRepository audienceRepository, CurrentUser currentUser) {
        this.audienceRepository = audienceRepository;
        this.currentUser = currentUser;
    }

    @Override
    public Page<AudienceDto> find(String query, boolean includeInactive, Pageable pageable) {
        String normalized = query == null ? "" : query.trim();
        Page<AudienceEntity> page = includeInactive && "ADMIN".equals(currentUser.role())
                ? audienceRepository.findByNumberContainingIgnoreCase(normalized, pageable)
                : audienceRepository.findByNumberContainingIgnoreCaseAndActiveTrue(normalized, pageable);
        return page.map(this::toDto);
    }

    @Override public AudienceDto getById(Long id) { return toDto(audienceRepository.findByIdAndActiveTrue(id).orElseThrow(() -> notFound(id))); }
    @Override @Transactional @PreAuthorize("hasRole('ADMIN')") public AudienceDto create(AudienceRequest request) {
        String number = request.number().trim();
        if (audienceRepository.existsByNumberIgnoreCase(number)) throw duplicate();
        AudienceEntity entity = new AudienceEntity(); entity.setNumber(number); entity.setActive(true);
        try { return toDto(audienceRepository.saveAndFlush(entity)); }
        catch (DataIntegrityViolationException exception) { throw duplicate(); }
    }
    @Override @Transactional @PreAuthorize("hasRole('ADMIN')") public AudienceDto update(Long id, AudienceRequest request) {
        AudienceEntity entity = audienceRepository.findById(id).orElseThrow(() -> notFound(id));
        String number = request.number().trim();
        if (audienceRepository.existsByNumberIgnoreCaseAndIdNot(number, id)) throw duplicate();
        entity.setNumber(number);
        try { audienceRepository.flush(); }
        catch (DataIntegrityViolationException exception) { throw duplicate(); }
        return toDto(entity);
    }
    @Override @Transactional @PreAuthorize("hasRole('ADMIN')") public void deactivate(Long id) {
        audienceRepository.findById(id).orElseThrow(() -> notFound(id)).setActive(false);
    }
    private AudienceDto toDto(AudienceEntity e) { return new AudienceDto(e.getId(), e.getNumber(), e.isActive()); }
    private NotFoundException notFound(Long id) { return new NotFoundException("Audience not found: " + id); }
    private ConflictException duplicate() { return new ConflictException("AUDIENCE_NUMBER_EXISTS", "Audience number already exists"); }
}
