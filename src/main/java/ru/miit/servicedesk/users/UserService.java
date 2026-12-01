package ru.miit.servicedesk.users;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ru.miit.servicedesk.users.dto.AdminResetPasswordRequest;
import ru.miit.servicedesk.users.dto.ChangeOwnPasswordRequest;
import ru.miit.servicedesk.users.dto.CreateUserRequest;
import ru.miit.servicedesk.users.dto.ReferenceDto;
import ru.miit.servicedesk.users.dto.UpdateUserRequest;
import ru.miit.servicedesk.users.dto.UserDto;

public interface UserService {
    UserDto create(CreateUserRequest request);
    UserDto getById(Long id);
    UserDto getCurrent(Long currentUserId);
    Page<UserDto> find(String query, Short roleId, Long departmentId, Pageable pageable);
    UserDto update(Long id, UpdateUserRequest request);
    void adminResetPassword(Long id, AdminResetPasswordRequest request);
    void changeOwnPassword(Long currentUserId, ChangeOwnPasswordRequest request);
    List<ReferenceDto> listRoles();
    List<ReferenceDto> listDepartments();
}
