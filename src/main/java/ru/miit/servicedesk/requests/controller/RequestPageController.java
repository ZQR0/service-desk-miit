package ru.miit.servicedesk.requests.controller;

import java.util.Set;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import ru.miit.servicedesk.catalog.service.CatalogService;
import ru.miit.servicedesk.common.BusinessRuleException;
import ru.miit.servicedesk.common.NotFoundException;
import ru.miit.servicedesk.common.PageablePolicy;
import ru.miit.servicedesk.requests.dto.CreateRequestRequest;
import ru.miit.servicedesk.requests.service.AudienceService;
import ru.miit.servicedesk.requests.service.RequestService;

@Controller
@RequestMapping("/requests")
public class RequestPageController {
    private final RequestService requests;
    private final CatalogService catalog;
    private final AudienceService audiences;

    public RequestPageController(RequestService requests, CatalogService catalog, AudienceService audiences) {
        this.requests = requests;
        this.catalog = catalog;
        this.audiences = audiences;
    }

    @GetMapping
    String list(@PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable, Model model) {
        Pageable normalized = PageablePolicy.normalize(pageable, Set.of("id", "createdAt", "dueAt", "status"));
        model.addAttribute("requests", requests.findVisible(normalized));
        return "requests/list";
    }

    @GetMapping("/new")
    String createForm(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new CreateRequestRequest(null, null, ""));
        }
        loadReferences(model);
        return "requests/form";
    }

    @PostMapping
    String create(@Valid @ModelAttribute("form") CreateRequestRequest form,
            BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            loadReferences(model);
            return "requests/form";
        }
        try {
            var created = requests.create(form);
            return "redirect:/requests/" + created.id();
        } catch (NotFoundException | BusinessRuleException exception) {
            binding.reject("request.create", exception.getMessage());
            loadReferences(model);
            return "requests/form";
        }
    }

    @GetMapping("/{id}")
    String details(@PathVariable Long id, Model model) {
        model.addAttribute("request", requests.getById(id));
        model.addAttribute("history", requests.getHistory(id));
        return "requests/details";
    }

    private void loadReferences(Model model) {
        model.addAttribute("services", catalog.find("", false,
                PageRequest.of(0, 100, Sort.by("nameService"))).getContent());
        model.addAttribute("audiences", audiences.find("", false,
                PageRequest.of(0, 100, Sort.by("number"))).getContent());
    }
}
