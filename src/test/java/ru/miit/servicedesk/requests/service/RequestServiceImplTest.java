package ru.miit.servicedesk.requests.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import ru.miit.servicedesk.catalog.entity.ServiceCatalogEntity;
import ru.miit.servicedesk.catalog.repository.ServiceCatalogRepository;
import ru.miit.servicedesk.common.NotFoundException;
import ru.miit.servicedesk.requests.dto.CreateRequestRequest;
import ru.miit.servicedesk.requests.entity.AudienceEntity;
import ru.miit.servicedesk.requests.entity.RequestEntity;
import ru.miit.servicedesk.requests.entity.RequestStatusEntity;
import ru.miit.servicedesk.requests.entity.RequestStatusHistoryEntity;
import ru.miit.servicedesk.requests.repository.AudienceRepository;
import ru.miit.servicedesk.requests.repository.RequestRepository;
import ru.miit.servicedesk.requests.repository.RequestStatusHistoryRepository;
import ru.miit.servicedesk.requests.repository.RequestStatusRepository;
import ru.miit.servicedesk.security.CurrentUser;
import ru.miit.servicedesk.users.DepartmentEntity;
import ru.miit.servicedesk.users.RoleEntity;
import ru.miit.servicedesk.users.UserEntity;
import ru.miit.servicedesk.users.UserRepository;

@ExtendWith(MockitoExtension.class)
class RequestServiceImplTest {
    @Mock RequestRepository requests;
    @Mock RequestStatusRepository statuses;
    @Mock RequestStatusHistoryRepository history;
    @Mock UserRepository users;
    @Mock AudienceRepository audiences;
    @Mock ServiceCatalogRepository catalog;
    @Mock CurrentUser currentUser;
    RequestServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new RequestServiceImpl(requests, statuses, history, users, audiences, catalog,
                currentUser, Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void createUsesCurrentUserAllowsOmittedDescriptionAndWritesInitialHistory() {
        UserEntity author = user(11L, "TEACHER", 4L);
        AudienceEntity audience = audience(true);
        ServiceCatalogEntity item = catalog(true);
        RequestStatusEntity status = status("PENDING_HEAD");
        when(currentUser.id()).thenReturn(11L);
        when(users.findDetailedById(11L)).thenReturn(Optional.of(author));
        when(audiences.findByIdAndActiveTrue(2L)).thenReturn(Optional.of(audience));
        when(catalog.findByIdAndActiveTrue(3L)).thenReturn(Optional.of(item));
        when(statuses.findByName("PENDING_HEAD")).thenReturn(Optional.of(status));
        when(requests.save(any())).thenAnswer(invocation -> {
            RequestEntity entity = invocation.getArgument(0);
            entity.setId(50L);
            return entity;
        });

        var result = service.create(new CreateRequestRequest(2L, 3L, null));

        assertThat(result.id()).isEqualTo(50L);
        assertThat(result.author().id()).isEqualTo(11L);
        assertThat(result.status()).isEqualTo("PENDING_HEAD");
        assertThat(result.description()).isNull();
        assertThat(result.createdAt()).isEqualTo("2026-12-01T10:00Z");
        assertThat(result.dueAt()).isEqualTo("2026-12-02T10:00Z");
        ArgumentCaptor<RequestStatusHistoryEntity> captor = ArgumentCaptor.forClass(RequestStatusHistoryEntity.class);
        verify(history).save(captor.capture());
        assertThat(captor.getValue().getFromStatus()).isNull();
        assertThat(captor.getValue().getToStatus()).isSameAs(status);
        assertThat(captor.getValue().getChangedBy()).isSameAs(author);
        assertThat(captor.getValue().getChangedAt()).isEqualTo(result.createdAt());
    }

    @Test
    void createRejectsInactiveReferences() {
        when(currentUser.id()).thenReturn(11L);
        when(users.findDetailedById(11L)).thenReturn(Optional.of(user(11L, "TEACHER", 4L)));
        when(audiences.findByIdAndActiveTrue(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(new CreateRequestRequest(2L, 3L, "Описание")))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void teacherSeesOnlyOwnRequests() {
        assertScope("TEACHER", 11L, 4L);
        verify(requests).findByAuthor_Id(11L, PageRequest.of(0, 20));
    }

    @Test
    void departmentRolesSeeRequestsFromTheirDepartment() {
        assertScope("DEPARTMENT_HEAD", 11L, 4L);
        assertScope("DEPARTMENT_STAFF", 11L, 4L);
        verify(requests, times(2)).findByAuthor_Department_Id(4L, PageRequest.of(0, 20));
    }

    @Test
    void dutyOfficerSeesOnlyAssignedRequests() {
        assertScope("DUTY_OFFICER", 11L, null);
        verify(requests).findByExecutor_Id(11L, PageRequest.of(0, 20));
    }

    @Test
    void adminSeesAllRequests() {
        assertScope("ADMIN", 11L, null);
        verify(requests).findAll(PageRequest.of(0, 20));
    }

    @Test
    void inaccessibleRequestLooksMissingAndHistoryUsesSameScope() {
        when(currentUser.id()).thenReturn(11L);
        when(currentUser.role()).thenReturn("TEACHER");
        when(requests.findDetailedById(99L)).thenReturn(Optional.of(request(99L, 12L, 4L, null)));

        assertThatThrownBy(() -> service.getById(99L)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.getHistory(99L)).isInstanceOf(NotFoundException.class);
    }

    private void assertScope(String role, Long userId, Long departmentId) {
        var pageable = PageRequest.of(0, 20);
        when(currentUser.role()).thenReturn(role);
        if (role.equals("TEACHER")) {
            when(currentUser.id()).thenReturn(userId);
            when(requests.findByAuthor_Id(userId, pageable)).thenReturn(new PageImpl<>(List.of()));
        }
        if (role.startsWith("DEPARTMENT_")) {
            when(currentUser.departmentId()).thenReturn(Optional.ofNullable(departmentId));
            when(requests.findByAuthor_Department_Id(departmentId, pageable)).thenReturn(new PageImpl<>(List.of()));
        }
        if (role.equals("DUTY_OFFICER")) {
            when(currentUser.id()).thenReturn(userId);
            when(requests.findByExecutor_Id(userId, pageable)).thenReturn(new PageImpl<>(List.of()));
        }
        if (role.equals("ADMIN")) when(requests.findAll(pageable)).thenReturn(new PageImpl<>(List.of()));
        assertThat(service.findVisible(pageable)).isEmpty();
    }

    private static RequestEntity request(Long id, Long authorId, Long departmentId, Long executorId) {
        RequestEntity entity = new RequestEntity();
        entity.setId(id);
        entity.setAuthor(user(authorId, "TEACHER", departmentId));
        if (executorId != null) entity.setExecutor(user(executorId, "DUTY_OFFICER", null));
        entity.setAudience(audience(true)); entity.setService(catalog(true)); entity.setStatus(status("PENDING_HEAD"));
        entity.setDescription("Описание");
        entity.setCreatedAt(java.time.OffsetDateTime.parse("2026-12-01T10:00:00Z"));
        entity.setDueAt(java.time.OffsetDateTime.parse("2026-12-02T10:00:00Z"));
        entity.setDeadlineHoursSnapshot(24);
        return entity;
    }

    private static UserEntity user(Long id, String roleName, Long departmentId) {
        RoleEntity role = new RoleEntity(); role.setNameRole(roleName);
        UserEntity user = new UserEntity(); user.setId(id); user.setLogin("user" + id);
        user.setName("Иван"); user.setLastName("Иванов"); user.setRole(role);
        if (departmentId != null) {
            DepartmentEntity department = new DepartmentEntity(); department.setId(departmentId); user.setDepartment(department);
        }
        return user;
    }

    private static AudienceEntity audience(boolean active) {
        AudienceEntity value = new AudienceEntity(); value.setId(2L); value.setNumber("А-101"); value.setActive(active); return value;
    }

    private static ServiceCatalogEntity catalog(boolean active) {
        ServiceCatalogEntity value = new ServiceCatalogEntity(); value.setId(3L); value.setNameService("Проектор");
        value.setDeadline(24); value.setActive(active); return value;
    }

    private static RequestStatusEntity status(String name) {
        RequestStatusEntity value = new RequestStatusEntity(); value.setId((short) 1); value.setName(name); return value;
    }
}
