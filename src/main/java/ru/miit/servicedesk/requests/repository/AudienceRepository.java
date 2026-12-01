package ru.miit.servicedesk.requests.repository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.miit.servicedesk.requests.entity.AudienceEntity;

@Repository
public interface AudienceRepository extends JpaRepository<AudienceEntity, Long> {
    Optional<AudienceEntity> findByIdAndActiveTrue(Long id);
    boolean existsByNumberIgnoreCase(String number);
    boolean existsByNumberIgnoreCaseAndIdNot(String number, Long id);
    Page<AudienceEntity> findByNumberContainingIgnoreCaseAndActiveTrue(String query, Pageable pageable);
    Page<AudienceEntity> findByNumberContainingIgnoreCase(String query, Pageable pageable);
}
