package ru.miit.servicedesk.users;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<RoleEntity, Short> {
    List<RoleEntity> findAllByOrderByNameRoleAsc();
}
