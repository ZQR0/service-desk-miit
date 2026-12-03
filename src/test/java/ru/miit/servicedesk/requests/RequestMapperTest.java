package ru.miit.servicedesk.requests;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import ru.miit.servicedesk.catalog.entity.ServiceCatalogEntity;
import ru.miit.servicedesk.requests.entity.AudienceEntity;
import ru.miit.servicedesk.requests.entity.RequestEntity;
import ru.miit.servicedesk.requests.entity.RequestStatusEntity;
import ru.miit.servicedesk.requests.mapper.RequestMapper;
import ru.miit.servicedesk.users.RoleEntity;
import ru.miit.servicedesk.users.UserEntity;

class RequestMapperTest {
    @Test
    void mapsCompleteRequestAndNullableAssignments() {
        RequestEntity entity = new RequestEntity();
        entity.setId(42L);
        entity.setAuthor(user());
        AudienceEntity audience = new AudienceEntity(); audience.setId(2L); audience.setNumber("А-101");
        ServiceCatalogEntity service = new ServiceCatalogEntity(); service.setId(3L); service.setNameService("Wi-Fi");
        RequestStatusEntity status = new RequestStatusEntity(); status.setName("PENDING_HEAD");
        entity.setAudience(audience); entity.setService(service); entity.setStatus(status);
        entity.setDescription("Нет сети");
        entity.setCreatedAt(OffsetDateTime.parse("2026-12-01T10:00:00Z"));
        entity.setDueAt(OffsetDateTime.parse("2026-12-02T10:00:00Z"));

        var dto = RequestMapper.toDto(entity);

        assertThat(dto.id()).isEqualTo(42L);
        assertThat(dto.author().displayName()).isEqualTo("Иванов Иван");
        assertThat(dto.audienceNumber()).isEqualTo("А-101");
        assertThat(dto.serviceName()).isEqualTo("Wi-Fi");
        assertThat(dto.status()).isEqualTo("PENDING_HEAD");
        assertThat(dto.approver()).isNull();
        assertThat(dto.executor()).isNull();
    }

    private static UserEntity user() {
        RoleEntity role = new RoleEntity(); role.setNameRole("TEACHER");
        UserEntity user = new UserEntity(); user.setId(1L); user.setLastName("Иванов"); user.setName("Иван"); user.setRole(role);
        return user;
    }
}
