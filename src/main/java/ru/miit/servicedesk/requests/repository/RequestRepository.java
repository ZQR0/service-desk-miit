package ru.miit.servicedesk.requests.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.miit.servicedesk.requests.entity.RequestEntity;

import java.util.Optional;

@Repository
public interface RequestRepository extends JpaRepository<RequestEntity, Long> {
    @EntityGraph(attributePaths = {"author", "author.department", "audience", "service", "status", "approver", "executor"})
    Optional<RequestEntity> findDetailedById(Long id);

    @EntityGraph(attributePaths = {"author", "author.department", "audience", "service", "status", "approver", "executor"})
    Page<RequestEntity> findByAuthor_Id(Long authorId, Pageable pageable);

    @EntityGraph(attributePaths = {"author", "author.department", "audience", "service", "status", "approver", "executor"})
    Page<RequestEntity> findByAuthor_Department_Id(Long departmentId, Pageable pageable);

    @EntityGraph(attributePaths = {"author", "author.department", "audience", "service", "status", "approver", "executor"})
    Page<RequestEntity> findByExecutor_Id(Long executorId, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"author", "author.department", "audience", "service", "status", "approver", "executor"})
    Page<RequestEntity> findAll(Pageable pageable);
}
