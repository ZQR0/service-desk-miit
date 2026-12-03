package ru.miit.servicedesk.web;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.miit.servicedesk.common.BusinessRuleException;
import ru.miit.servicedesk.security.CurrentUser;
import ru.miit.servicedesk.users.UserService;
import ru.miit.servicedesk.users.dto.ChangeOwnPasswordRequest;

@Controller
@RequestMapping("/profile")
public class ProfilePageController {
    private final UserService users;
    private final CurrentUser currentUser;

    public ProfilePageController(UserService users, CurrentUser currentUser) {
        this.users = users;
        this.currentUser = currentUser;
    }

    @GetMapping
    String profile(Model model) {
        model.addAttribute("user", users.getCurrent(currentUser.id()));
        return "profile/view";
    }

    @GetMapping("/password")
    String password(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new ChangeOwnPasswordRequest("", ""));
        }
        return "profile/password";
    }

    @PostMapping("/password")
    String changePassword(@Valid @ModelAttribute("form") ChangeOwnPasswordRequest form,
            BindingResult binding, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            return "profile/password";
        }
        try {
            users.changeOwnPassword(currentUser.id(), form);
        } catch (BusinessRuleException exception) {
            binding.rejectValue("currentPassword", exception.getCode(), exception.getMessage());
            return "profile/password";
        }
        redirect.addFlashAttribute("message", "Пароль изменён. Войдите снова.");
        return "redirect:/login?passwordChanged";
    }
}
