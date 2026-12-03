package ru.miit.servicedesk.requests.repository;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.miit.servicedesk.requests.entity.RequestStatusHistoryEntity;

public interface RequestStatusHistoryRepository extends JpaRepository<RequestStatusHistoryEntity, Long> {
    @EntityGraph(attributePaths = {"fromStatus", "toStatus", "changedBy"})
    List<RequestStatusHistoryEntity> findByRequest_IdOrderByChangedAtAscIdAsc(Long requestId);
}
