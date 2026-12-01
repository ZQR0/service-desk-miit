package ru.miit.servicedesk.users;

import java.net.URI;
import java.util.Set;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.miit.servicedesk.common.PageResponse;
import ru.miit.servicedesk.common.PageablePolicy;
import ru.miit.servicedesk.security.CurrentUser;
import ru.miit.servicedesk.users.dto.AdminResetPasswordRequest;
import ru.miit.servicedesk.users.dto.ChangeOwnPasswordRequest;
import ru.miit.servicedesk.users.dto.CreateUserRequest;
import ru.miit.servicedesk.users.dto.UpdateUserRequest;
import ru.miit.servicedesk.users.dto.UserDto;

@RestController
@RequestMapping("/api/v1/users")
public class UserRestController {
    private static final Set<String> SORTS = Set.of("id", "login", "name", "lastName");
    private final UserService userService;
    private final CurrentUser currentUser;

    public UserRestController(UserService userService, CurrentUser currentUser) {
        this.userService = userService;
        this.currentUser = currentUser;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    ResponseEntity<UserDto> create(@Valid @RequestBody CreateUserRequest request) {
        UserDto created = userService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/users/" + created.id())).body(created);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    PageResponse<UserDto> find(@RequestParam(defaultValue = "") String query,
            @RequestParam(required = false) Short roleId,
            @RequestParam(required = false) Long departmentId,
            Pageable pageable) {
        Pageable normalized = PageablePolicy.normalize(pageable, SORTS);
        return PageResponse.from(userService.find(query, roleId, departmentId, normalized), value -> value);
    }

    @GetMapping("/me")
    UserDto me() {
        return userService.getCurrent(currentUser.id());
    }

    @PutMapping("/me/password")
    ResponseEntity<Void> changeOwnPassword(@Valid @RequestBody ChangeOwnPasswordRequest request) {
        userService.changeOwnPassword(currentUser.id(), request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    UserDto get(@PathVariable Long id) {
        return userService.getById(id);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    UserDto update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        return userService.update(id, request);
    }

    @PutMapping("/{id}/password")
    @PreAuthorize("hasRole('ADMIN')")
    ResponseEntity<Void> resetPassword(@PathVariable Long id,
            @Valid @RequestBody AdminResetPasswordRequest request) {
        userService.adminResetPassword(id, request);
        return ResponseEntity.noContent().build();
    }
}
