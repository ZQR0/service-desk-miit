package ru.miit.servicedesk.users;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import ru.miit.servicedesk.users.dto.UserDto;
import ru.miit.servicedesk.users.mapper.UserMapper;

class UserMapperTest {

    @Test
    void mapsSafeUserFieldsAndBuildsDisplayName() {
        UserEntity user = user("Иван", "Иванов", "Иванович", RoleName.TEACHER, department());

        UserDto dto = UserMapper.toDto(user);

        assertThat(dto).isEqualTo(new UserDto(
                7L, "teacher", "Иван", "Иванов", "Иванович",
                (short) 1, "TEACHER", 3L, "Кафедра ИТ"
        ));
        assertThat(UserMapper.toSummary(user).displayName()).isEqualTo("Иванов Иван Иванович");
        assertThat(dto.toString()).doesNotContain("hash");
    }

    @Test
    void mapsNullableDepartmentAndPatronymic() {
        UserEntity user = user("Админ", "Админов", null, RoleName.ADMIN, null);

        assertThat(UserMapper.toDto(user).departmentId()).isNull();
        assertThat(UserMapper.toSummary(user).displayName()).isEqualTo("Админов Админ");
    }

    static UserEntity user(
            String name,
            String lastName,
            String patronymic,
            RoleName roleName,
            DepartmentEntity department
    ) {
        RoleEntity role = new RoleEntity();
        ReflectionTestUtils.setField(role, "id", (short) (roleName.ordinal() + 1));
        role.setNameRole(roleName.name());
        UserEntity user = new UserEntity();
        user.setId(7L);
        user.setLogin("teacher");
        user.setPasswordHash("hash");
        user.setName(name);
        user.setLastName(lastName);
        user.setPatronymic(patronymic);
        user.setRole(role);
        user.setDepartment(department);
        return user;
    }

    static DepartmentEntity department() {
        DepartmentEntity department = new DepartmentEntity();
        department.setId(3L);
        department.setName("Кафедра ИТ");
        return department;
    }
}
