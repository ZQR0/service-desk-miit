package ru.miit.servicedesk.users.mapper;

import java.util.stream.Stream;
import org.springframework.security.core.userdetails.UserDetails;
import ru.miit.servicedesk.security.dto.DefaultUserDetails;
import ru.miit.servicedesk.users.DepartmentEntity;
import ru.miit.servicedesk.users.UserEntity;
import ru.miit.servicedesk.users.dto.UserDto;
import ru.miit.servicedesk.users.dto.UserSummaryDto;

public final class UserMapper {
    private UserMapper() {
    }

    public static UserDto toDto(UserEntity user) {
        DepartmentEntity department = user.getDepartment();
        return new UserDto(
                user.getId(), user.getLogin(), user.getName(), user.getLastName(), user.getPatronymic(),
                user.getRole().getId(), user.getRole().getNameRole(),
                department == null ? null : department.getId(),
                department == null ? null : department.getName()
        );
    }

    public static UserSummaryDto toSummary(UserEntity user) {
        if (user == null) {
            return null;
        }
        String displayName = Stream.of(user.getLastName(), user.getName(), user.getPatronymic())
                .filter(value -> value != null && !value.isBlank())
                .reduce((left, right) -> left + " " + right)
                .orElse(user.getLogin());
        return new UserSummaryDto(user.getId(), displayName);
    }

    public static UserDetails toUserDetails(UserEntity user) {
        if (user == null) {
            throw new NullPointerException("User in mapper cannot be null");
        }
        return new DefaultUserDetails(user.getLogin(), user.getPasswordHash(), user.getRole().getNameRole());
    }
}
