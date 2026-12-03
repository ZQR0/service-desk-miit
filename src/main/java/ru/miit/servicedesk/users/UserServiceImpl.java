package ru.miit.servicedesk.users;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.miit.servicedesk.common.BusinessRuleException;
import ru.miit.servicedesk.common.ConflictException;
import ru.miit.servicedesk.common.NotFoundException;
import ru.miit.servicedesk.users.dto.AdminResetPasswordRequest;
import ru.miit.servicedesk.users.dto.ChangeOwnPasswordRequest;
import ru.miit.servicedesk.users.dto.CreateUserRequest;
import ru.miit.servicedesk.users.dto.ReferenceDto;
import ru.miit.servicedesk.users.dto.UpdateUserRequest;
import ru.miit.servicedesk.users.dto.UserDto;
import ru.miit.servicedesk.users.mapper.UserMapper;

@Service
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository userRepository, RoleRepository roleRepository,
            DepartmentRepository departmentRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public UserDto create(CreateUserRequest request) {
        String login = request.login().trim();
        if (userRepository.existsByLoginIgnoreCase(login)) {
            throw new ConflictException("LOGIN_ALREADY_EXISTS", "Login is already occupied");
        }
        UserEntity user = new UserEntity();
        user.setLogin(login);
        apply(user, request.name(), request.lastName(), request.patronymic(), request.roleId(), request.departmentId());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        try {
            return UserMapper.toDto(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("LOGIN_ALREADY_EXISTS", "Login is already occupied");
        }
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public UserDto getById(Long id) {
        return UserMapper.toDto(getRequired(id));
    }

    @Override
    public UserDto getCurrent(Long currentUserId) {
        return getById(currentUserId);
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public Page<UserDto> find(String query, Short roleId, Long departmentId, Pageable pageable) {
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        Specification<UserEntity> specification = (root, criteriaQuery, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (!normalized.isEmpty()) {
                String pattern = "%" + normalized + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("login")), pattern),
                        builder.like(builder.lower(root.get("name")), pattern),
                        builder.like(builder.lower(root.get("lastName")), pattern)
                ));
            }
            if (roleId != null) {
                predicates.add(builder.equal(root.get("role").get("id"), roleId));
            }
            if (departmentId != null) {
                predicates.add(builder.equal(root.get("department").get("id"), departmentId));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        return userRepository.findAll(specification, pageable).map(UserMapper::toDto);
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public UserDto update(Long id, UpdateUserRequest request) {
        UserEntity user = getRequired(id);
        RoleEntity newRole = getRole(request.roleId());
        RoleName oldRoleName = RoleName.fromDatabase(user.getRole().getNameRole());
        RoleName newRoleName = RoleName.fromDatabase(newRole.getNameRole());
        if (oldRoleName == RoleName.ADMIN && newRoleName != RoleName.ADMIN
                && userRepository.countByRole_NameRole(RoleName.ADMIN.name()) <= 1) {
            throw new ConflictException("LAST_ADMIN_REQUIRED", "At least one administrator is required");
        }
        apply(user, request.name(), request.lastName(), request.patronymic(), newRole, request.departmentId());
        try {
            userRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("LAST_ADMIN_REQUIRED", "At least one administrator is required");
        }
        return UserMapper.toDto(user);
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void adminResetPassword(Long id, AdminResetPasswordRequest request) {
        getRequired(id).setPasswordHash(passwordEncoder.encode(request.password()));
    }

    @Override
    @Transactional
    public void changeOwnPassword(Long currentUserId, ChangeOwnPasswordRequest request) {
        UserEntity user = getRequired(currentUserId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("CURRENT_PASSWORD_INVALID", "Current password is invalid");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    }

    @Override
    public List<ReferenceDto> listRoles() {
        return roleRepository.findAllByOrderByNameRoleAsc().stream()
                .map(role -> new ReferenceDto(role.getId().longValue(), role.getNameRole())).toList();
    }

    @Override
    public List<ReferenceDto> listDepartments() {
        return departmentRepository.findAllByOrderByNameAsc().stream()
                .map(department -> new ReferenceDto(department.getId(), department.getName())).toList();
    }

    private void apply(UserEntity user, String name, String lastName, String patronymic,
            Short roleId, Long departmentId) {
        apply(user, name, lastName, patronymic, getRole(roleId), departmentId);
    }

    private void apply(UserEntity user, String name, String lastName, String patronymic,
            RoleEntity role, Long departmentId) {
        RoleName roleName = RoleName.fromDatabase(role.getNameRole());
        if (roleName.isDepartmentRequired() && departmentId == null) {
            throw new BusinessRuleException("DEPARTMENT_REQUIRED", "Department is required for role " + roleName.name());
        }
        DepartmentEntity department = departmentId == null ? null : departmentRepository.findById(departmentId)
                .orElseThrow(() -> new NotFoundException("Department not found: " + departmentId));
        user.setName(name.trim());
        user.setLastName(lastName.trim());
        user.setPatronymic(patronymic == null || patronymic.isBlank() ? null : patronymic.trim());
        user.setRole(role);
        user.setDepartment(department);
    }

    private RoleEntity getRole(Short roleId) {
        return roleRepository.findById(roleId)
                .orElseThrow(() -> new NotFoundException("Role not found: " + roleId));
    }

    private UserEntity getRequired(Long id) {
        return userRepository.findDetailedById(id)
                .orElseThrow(() -> new NotFoundException("User not found: " + id));
    }
}
