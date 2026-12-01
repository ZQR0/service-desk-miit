package ru.miit.servicedesk.users;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<UserEntity, Long>, JpaSpecificationExecutor<UserEntity> {
    @EntityGraph(attributePaths = {"role", "department"})
    Optional<UserEntity> findByLoginIgnoreCase(String login);

    boolean existsByLoginIgnoreCase(String login);

    @EntityGraph(attributePaths = {"role", "department"})
    @Query("select user from UserEntity user where user.id = :id")
    Optional<UserEntity> findDetailedById(@Param("id") Long id);

    @Override
    @EntityGraph(attributePaths = {"role", "department"})
    Page<UserEntity> findAll(Specification<UserEntity> specification, Pageable pageable);

    long countByRole_NameRole(String role);
}
