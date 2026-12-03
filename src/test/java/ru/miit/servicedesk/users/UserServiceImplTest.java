package ru.miit.servicedesk.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.util.ReflectionTestUtils;

import ru.miit.servicedesk.common.BusinessRuleException;
import ru.miit.servicedesk.common.ConflictException;
import ru.miit.servicedesk.common.NotFoundException;
import ru.miit.servicedesk.users.dto.AdminResetPasswordRequest;
import ru.miit.servicedesk.users.dto.ChangeOwnPasswordRequest;
import ru.miit.servicedesk.users.dto.CreateUserRequest;
import ru.miit.servicedesk.users.dto.UpdateUserRequest;
import ru.miit.servicedesk.users.dto.UserDto;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {
    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private DepartmentRepository departmentRepository;
    @Mock private PasswordEncoder passwordEncoder;

    private UserServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserServiceImpl(
                userRepository, roleRepository, departmentRepository, passwordEncoder
        );
    }

    @Test
    void administrativeMethodsHaveServiceLevelRoleGuard() throws Exception {
        for (String method : new String[]{"create", "getById", "find", "update", "adminResetPassword"}) {
            var candidate = java.util.Arrays.stream(UserServiceImpl.class.getMethods())
                    .filter(value -> value.getName().equals(method)).findFirst().orElseThrow();
            assertThat(candidate.getAnnotation(PreAuthorize.class))
                    .extracting(PreAuthorize::value).isEqualTo("hasRole('ADMIN')");
        }
    }

    @Test
    void createsUserWithNormalizedFieldsAndEncodedPassword() {
        RoleEntity role = role((short) 1, RoleName.TEACHER);
        DepartmentEntity department = UserMapperTest.department();
        when(userRepository.existsByLoginIgnoreCase("teacher.one")).thenReturn(false);
        when(roleRepository.findById((short) 1)).thenReturn(Optional.of(role));
        when(departmentRepository.findById(3L)).thenReturn(Optional.of(department));
        when(passwordEncoder.encode("Password123!")).thenReturn("bcrypt");
        when(userRepository.saveAndFlush(any(UserEntity.class))).thenAnswer(invocation -> {
            UserEntity user = invocation.getArgument(0);
            user.setId(42L);
            return user;
        });

        UserDto created = service.create(new CreateUserRequest(
                "  teacher.one  ", "Password123!", " Иван ", " Иванов ", " Иванович ",
                (short) 1, 3L
        ));

        assertThat(created.login()).isEqualTo("teacher.one");
        assertThat(created.name()).isEqualTo("Иван");
        assertThat(created.lastName()).isEqualTo("Иванов");
        ArgumentCaptor<UserEntity> saved = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("bcrypt");
    }

    @Test
    void rejectsDuplicateLoginCaseInsensitivelyBeforeEncoding() {
        when(userRepository.existsByLoginIgnoreCase("ADMIN")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new CreateUserRequest(
                " ADMIN ", "Password123!", "A", "B", null, (short) 5, null)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Login is already occupied");

        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void requiresDepartmentForTeacherAndDepartmentRoles() {
        when(userRepository.existsByLoginIgnoreCase("teacher")).thenReturn(false);
        when(roleRepository.findById((short) 1)).thenReturn(Optional.of(role((short) 1, RoleName.TEACHER)));

        assertThatThrownBy(() -> service.create(new CreateUserRequest(
                "teacher", "Password123!", "A", "B", null, (short) 1, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Department is required for role TEACHER");
    }

    @Test
    void allowsAdminWithoutDepartment() {
        when(userRepository.existsByLoginIgnoreCase("admin2")).thenReturn(false);
        when(roleRepository.findById((short) 5)).thenReturn(Optional.of(role((short) 5, RoleName.ADMIN)));
        when(passwordEncoder.encode("Password123!")).thenReturn("bcrypt");
        when(userRepository.saveAndFlush(any(UserEntity.class))).thenAnswer(invocation -> {
            UserEntity user = invocation.getArgument(0);
            user.setId(9L);
            return user;
        });

        UserDto created = service.create(new CreateUserRequest(
                "admin2", "Password123!", "A", "B", null, (short) 5, null));

        assertThat(created.departmentId()).isNull();
    }

    @Test
    void reportsMissingRoleAsNotFound() {
        when(userRepository.existsByLoginIgnoreCase("user")).thenReturn(false);
        when(roleRepository.findById((short) 99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(new CreateUserRequest(
                "user", "Password123!", "A", "B", null, (short) 99, 3L)))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Role not found: 99");
    }

    @Test
    void preventsDemotingTheLastAdministrator() {
        UserEntity admin = UserMapperTest.user("A", "B", null, RoleName.ADMIN, null);
        when(userRepository.findDetailedById(7L)).thenReturn(Optional.of(admin));
        when(roleRepository.findById((short) 4)).thenReturn(Optional.of(role((short) 4, RoleName.DUTY_OFFICER)));
        when(userRepository.countByRole_NameRole("ADMIN")).thenReturn(1L);

        assertThatThrownBy(() -> service.update(7L, new UpdateUserRequest(
                "A", "B", null, (short) 4, null)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("At least one administrator is required");
    }

    @Test
    void ownPasswordChangeRequiresCurrentPassword() {
        UserEntity user = UserMapperTest.user("A", "B", null, RoleName.ADMIN, null);
        user.setPasswordHash("old-hash");
        when(userRepository.findDetailedById(7L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "old-hash")).thenReturn(false);

        assertThatThrownBy(() -> service.changeOwnPassword(
                7L, new ChangeOwnPasswordRequest("wrong", "NewPassword123!")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Current password is invalid");
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void changesOwnPasswordAfterVerification() {
        UserEntity user = UserMapperTest.user("A", "B", null, RoleName.ADMIN, null);
        user.setPasswordHash("old-hash");
        when(userRepository.findDetailedById(7L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Current123!", "old-hash")).thenReturn(true);
        when(passwordEncoder.encode("NewPassword123!")).thenReturn("new-hash");

        service.changeOwnPassword(
                7L, new ChangeOwnPasswordRequest("Current123!", "NewPassword123!"));

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
    }

    @Test
    void administratorCanResetPasswordWithoutOldValue() {
        UserEntity user = UserMapperTest.user("A", "B", null, RoleName.ADMIN, null);
        when(userRepository.findDetailedById(7L)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("ResetPassword123!")).thenReturn("reset-hash");

        service.adminResetPassword(7L, new AdminResetPasswordRequest("ResetPassword123!"));

        assertThat(user.getPasswordHash()).isEqualTo("reset-hash");
    }

    private static RoleEntity role(short id, RoleName name) {
        RoleEntity role = new RoleEntity();
        ReflectionTestUtils.setField(role, "id", id);
        role.setNameRole(name.name());
        return role;
    }
}
