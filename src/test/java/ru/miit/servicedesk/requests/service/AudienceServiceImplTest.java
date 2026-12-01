package ru.miit.servicedesk.requests.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import ru.miit.servicedesk.common.ConflictException;
import ru.miit.servicedesk.requests.dto.AudienceRequest;
import ru.miit.servicedesk.requests.entity.AudienceEntity;
import ru.miit.servicedesk.requests.repository.AudienceRepository;
import ru.miit.servicedesk.security.CurrentUser;

@ExtendWith(MockitoExtension.class)
class AudienceServiceImplTest {
    @Mock AudienceRepository repository;
    @Mock CurrentUser currentUser;
    AudienceServiceImpl service;

    @BeforeEach void setUp() { service = new AudienceServiceImpl(repository, currentUser); }

    @Test void nonAdminCannotIncludeInactive() {
        PageRequest page = PageRequest.of(0, 20);
        when(currentUser.role()).thenReturn("TEACHER");
        when(repository.findByNumberContainingIgnoreCaseAndActiveTrue("", page))
                .thenReturn(new PageImpl<>(List.of(entity(true))));
        assertThat(service.find(" ", true, page).getContent()).hasSize(1);
        verify(repository).findByNumberContainingIgnoreCaseAndActiveTrue("", page);
    }

    @Test void duplicateNumberIsConflict() {
        when(repository.existsByNumberIgnoreCase("Д-401")).thenReturn(true);
        assertThatThrownBy(() -> service.create(new AudienceRequest(" Д-401 ")))
                .isInstanceOf(ConflictException.class);
    }

    @Test void deactivateIsSoftAndIdempotent() {
        AudienceEntity entity = entity(true);
        when(repository.findById(2L)).thenReturn(Optional.of(entity));
        service.deactivate(2L); service.deactivate(2L);
        assertThat(entity.isActive()).isFalse();
    }

    private AudienceEntity entity(boolean active) {
        AudienceEntity entity = new AudienceEntity();
        entity.setId(2L); entity.setNumber("Д-401"); entity.setActive(active); return entity;
    }
}
