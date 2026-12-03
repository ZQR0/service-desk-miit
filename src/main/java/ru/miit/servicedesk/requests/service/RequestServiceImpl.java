package ru.miit.servicedesk.requests.service;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.miit.servicedesk.catalog.repository.ServiceCatalogRepository;
import ru.miit.servicedesk.common.BusinessRuleException;
import ru.miit.servicedesk.common.NotFoundException;
import ru.miit.servicedesk.requests.RequestStatus;
import ru.miit.servicedesk.requests.dto.CreateRequestRequest;
import ru.miit.servicedesk.requests.dto.RequestDto;
import ru.miit.servicedesk.requests.dto.RequestHistoryDto;
import ru.miit.servicedesk.requests.entity.RequestEntity;
import ru.miit.servicedesk.requests.entity.RequestStatusHistoryEntity;
import ru.miit.servicedesk.requests.mapper.RequestMapper;
import ru.miit.servicedesk.requests.repository.AudienceRepository;
import ru.miit.servicedesk.requests.repository.RequestRepository;
import ru.miit.servicedesk.requests.repository.RequestStatusHistoryRepository;
import ru.miit.servicedesk.requests.repository.RequestStatusRepository;
import ru.miit.servicedesk.security.CurrentUser;
import ru.miit.servicedesk.users.RoleName;
import ru.miit.servicedesk.users.UserEntity;
import ru.miit.servicedesk.users.UserRepository;

@Service
@Transactional(readOnly = true)
public class RequestServiceImpl implements RequestService {
    private final RequestRepository requests;
    private final RequestStatusRepository statuses;
    private final RequestStatusHistoryRepository history;
    private final UserRepository users;
    private final AudienceRepository audiences;
    private final ServiceCatalogRepository catalog;
    private final CurrentUser currentUser;
    private final Clock clock;

    public RequestServiceImpl(RequestRepository requests, RequestStatusRepository statuses,
            RequestStatusHistoryRepository history, UserRepository users, AudienceRepository audiences,
            ServiceCatalogRepository catalog, CurrentUser currentUser, Clock clock) {
        this.requests = requests;
        this.statuses = statuses;
        this.history = history;
        this.users = users;
        this.audiences = audiences;
        this.catalog = catalog;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    @Override
    @Transactional
    public RequestDto create(CreateRequestRequest input) {
        UserEntity author = users.findDetailedById(currentUser.id())
                .orElseThrow(() -> new NotFoundException("Текущий пользователь не найден"));
        var audience = audiences.findByIdAndActiveTrue(input.audienceId())
                .orElseThrow(() -> new NotFoundException("Аудитория не найдена или недоступна"));
        var service = catalog.findByIdAndActiveTrue(input.serviceId())
                .orElseThrow(() -> new NotFoundException("Услуга не найдена или недоступна"));
        var status = statuses.findByName(RequestStatus.PENDING_HEAD.name())
                .orElseThrow(() -> new BusinessRuleException("INITIAL_STATUS_MISSING", "Начальный статус не настроен"));
        OffsetDateTime now = OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);

        RequestEntity entity = new RequestEntity();
        entity.setAuthor(author);
        entity.setAudience(audience);
        entity.setService(service);
        entity.setStatus(status);
        entity.setDescription(input.description() == null || input.description().isBlank()
                ? null : input.description().trim());
        entity.setCreatedAt(now);
        entity.setDeadlineHoursSnapshot(service.getDeadline());
        entity.setDueAt(now.plusHours(service.getDeadline()));
        RequestEntity saved = requests.save(entity);

        RequestStatusHistoryEntity initial = new RequestStatusHistoryEntity();
        initial.setRequest(saved);
        initial.setToStatus(status);
        initial.setChangedBy(author);
        initial.setChangedAt(now);
        history.save(initial);
        return RequestMapper.toDto(saved);
    }

    @Override
    public RequestDto getById(Long id) {
        return RequestMapper.toDto(requireVisible(id));
    }

    @Override
    public Page<RequestDto> findVisible(Pageable pageable) {
        RoleName role = RoleName.fromDatabase(currentUser.role());
        Page<RequestEntity> page = switch (role) {
            case TEACHER -> requests.findByAuthor_Id(currentUser.id(), pageable);
            case DEPARTMENT_HEAD, DEPARTMENT_STAFF -> requests.findByAuthor_Department_Id(
                    currentUser.departmentId().orElseThrow(() ->
                            new BusinessRuleException("DEPARTMENT_REQUIRED", "Для роли не указано подразделение")), pageable);
            case DUTY_OFFICER -> requests.findByExecutor_Id(currentUser.id(), pageable);
            case ADMIN -> requests.findAll(pageable);
        };
        return page.map(RequestMapper::toDto);
    }

    @Override
    public List<RequestHistoryDto> getHistory(Long id) {
        requireVisible(id);
        return history.findByRequest_IdOrderByChangedAtAscIdAsc(id).stream()
                .map(RequestMapper::toHistoryDto)
                .toList();
    }

    private RequestEntity requireVisible(Long id) {
        RequestEntity entity = requests.findDetailedById(id)
                .orElseThrow(() -> new NotFoundException("Заявка не найдена"));
        if (!isVisible(entity)) {
            throw new NotFoundException("Заявка не найдена");
        }
        return entity;
    }

    private boolean isVisible(RequestEntity entity) {
        return switch (RoleName.fromDatabase(currentUser.role())) {
            case TEACHER -> entity.getAuthor().getId().equals(currentUser.id());
            case DEPARTMENT_HEAD, DEPARTMENT_STAFF -> currentUser.departmentId()
                    .map(id -> entity.getAuthor().getDepartment() != null
                            && id.equals(entity.getAuthor().getDepartment().getId()))
                    .orElse(false);
            case DUTY_OFFICER -> entity.getExecutor() != null
                    && entity.getExecutor().getId().equals(currentUser.id());
            case ADMIN -> true;
        };
    }
}
