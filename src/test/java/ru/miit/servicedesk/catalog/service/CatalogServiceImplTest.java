package ru.miit.servicedesk.catalog.service;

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
import ru.miit.servicedesk.catalog.dto.CatalogItemRequest;
import ru.miit.servicedesk.catalog.entity.ServiceCatalogEntity;
import ru.miit.servicedesk.catalog.repository.ServiceCatalogRepository;
import ru.miit.servicedesk.common.ConflictException;
import ru.miit.servicedesk.security.CurrentUser;

@ExtendWith(MockitoExtension.class)
class CatalogServiceImplTest {
    @Mock private ServiceCatalogRepository repository;
    @Mock private CurrentUser currentUser;
    private CatalogServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new CatalogServiceImpl(repository, currentUser);
    }

    @Test
    void nonAdminCannotIncludeInactiveItems() {
        PageRequest pageable = PageRequest.of(0, 20);
        when(currentUser.role()).thenReturn("TEACHER");
        when(repository.findByNameServiceContainingIgnoreCaseAndActiveTrue("", pageable))
                .thenReturn(new PageImpl<>(List.of(entity(true)), pageable, 1));

        assertThat(service.find(" ", true, pageable).getContent()).hasSize(1);
        verify(repository).findByNameServiceContainingIgnoreCaseAndActiveTrue("", pageable);
    }

    @Test
    void adminCanIncludeInactiveItems() {
        PageRequest pageable = PageRequest.of(0, 20);
        when(currentUser.role()).thenReturn("ADMIN");
        when(repository.findByNameServiceContainingIgnoreCase("wi", pageable))
                .thenReturn(new PageImpl<>(List.of(entity(false)), pageable, 1));

        assertThat(service.find(" wi ", true, pageable).getContent()).singleElement()
                .satisfies(item -> assertThat(item.active()).isFalse());
    }

    @Test
    void createNormalizesNameAndRejectsDuplicates() {
        when(repository.existsByNameServiceIgnoreCase("Сеть")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new CatalogItemRequest(" Сеть ", null, 24)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Service name already exists");
    }

    @Test
    void deactivateIsIdempotentSoftDelete() {
        ServiceCatalogEntity entity = entity(true);
        when(repository.findById(5L)).thenReturn(Optional.of(entity));

        service.deactivate(5L);
        service.deactivate(5L);

        assertThat(entity.isActive()).isFalse();
    }

    private static ServiceCatalogEntity entity(boolean active) {
        ServiceCatalogEntity entity = new ServiceCatalogEntity();
        entity.setId(5L);
        entity.setNameService("Wi-Fi");
        entity.setDescription("Network");
        entity.setDeadline(24);
        entity.setActive(active);
        return entity;
    }
}
