package ru.miit.servicedesk.users;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.miit.servicedesk.users.dto.ReferenceDto;

@RestController
public class ReferenceRestController {
    private final UserService userService;

    public ReferenceRestController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/api/v1/roles")
    List<ReferenceDto> roles() {
        return userService.listRoles();
    }

    @GetMapping("/api/v1/departments")
    List<ReferenceDto> departments() {
        return userService.listDepartments();
    }
}
