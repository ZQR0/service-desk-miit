package ru.miit.servicedesk.users;

import java.util.Set;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.miit.servicedesk.common.PageablePolicy;
import ru.miit.servicedesk.common.BusinessRuleException;
import ru.miit.servicedesk.common.ConflictException;
import ru.miit.servicedesk.common.NotFoundException;
import ru.miit.servicedesk.users.dto.AdminResetPasswordRequest;
import ru.miit.servicedesk.users.dto.CreateUserRequest;
import ru.miit.servicedesk.users.dto.UpdateUserRequest;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class UserPageController {
    private final UserService users;

    public UserPageController(UserService users) { this.users = users; }

    @GetMapping
    String index() { return "admin/index"; }

    @GetMapping("/users")
    String list(@RequestParam(defaultValue = "") String query,
            @RequestParam(required = false) Short roleId,
            @RequestParam(required = false) Long departmentId,
            @PageableDefault(size = 20) Pageable pageable, Model model) {
        model.addAttribute("users", users.find(query, roleId, departmentId,
                PageablePolicy.normalize(pageable, Set.of("id", "login", "name", "lastName"))));
        model.addAttribute("roles", users.listRoles()); model.addAttribute("departments", users.listDepartments());
        model.addAttribute("query", query); model.addAttribute("roleId", roleId); model.addAttribute("departmentId", departmentId);
        return "admin/users/list";
    }

    @GetMapping("/users/new")
    String newForm(Model model) {
        model.addAttribute("form", new CreateUserRequest("", "", "", "", "", null, null));
        references(model); model.addAttribute("edit", false); return "admin/users/form";
    }

    @PostMapping("/users")
    String create(@Valid @ModelAttribute("form") CreateUserRequest form, BindingResult binding, Model model) {
        if (!binding.hasErrors()) try { users.create(form); return "redirect:/admin/users"; }
        catch (ConflictException | BusinessRuleException | NotFoundException exception) {
            binding.reject("user.create", exception.getMessage());
        }
        references(model); model.addAttribute("edit", false); return "admin/users/form";
    }

    @GetMapping("/users/{id}/edit")
    String editForm(@PathVariable Long id, Model model) {
        var user = users.getById(id);
        model.addAttribute("form", new UpdateUserRequest(user.name(), user.lastName(), user.patronymic(), user.roleId(), user.departmentId()));
        model.addAttribute("user", user); model.addAttribute("edit", true); references(model); return "admin/users/form";
    }

    @PostMapping("/users/{id}")
    String update(@PathVariable Long id, @Valid @ModelAttribute("form") UpdateUserRequest form,
            BindingResult binding, Model model) {
        if (!binding.hasErrors()) try { users.update(id, form); return "redirect:/admin/users"; }
        catch (ConflictException | BusinessRuleException | NotFoundException exception) {
            binding.reject("user.update", exception.getMessage());
        }
        model.addAttribute("user", users.getById(id)); model.addAttribute("edit", true); references(model); return "admin/users/form";
    }

    @GetMapping("/users/{id}/password")
    String passwordForm(@PathVariable Long id, Model model) {
        model.addAttribute("user", users.getById(id)); model.addAttribute("form", new AdminResetPasswordRequest(""));
        return "admin/users/password";
    }

    @PostMapping("/users/{id}/password")
    String password(@PathVariable Long id, @Valid @ModelAttribute("form") AdminResetPasswordRequest form,
            BindingResult binding, Model model) {
        if (binding.hasErrors()) { model.addAttribute("user", users.getById(id)); return "admin/users/password"; }
        users.adminResetPassword(id, form); return "redirect:/admin/users";
    }

    private void references(Model model) {
        model.addAttribute("roles", users.listRoles()); model.addAttribute("departments", users.listDepartments());
    }
}
