package ru.miit.servicedesk.catalog.controller;

import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import java.util.Set;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import ru.miit.servicedesk.catalog.dto.CatalogItemRequest;
import ru.miit.servicedesk.catalog.service.CatalogService;
import ru.miit.servicedesk.common.BusinessRuleException;
import ru.miit.servicedesk.common.ConflictException;
import ru.miit.servicedesk.common.PageablePolicy;

@Controller
@RequestMapping("/admin/catalog")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCatalogPageController {
    private final CatalogService catalog;
    public AdminCatalogPageController(CatalogService catalog) { this.catalog = catalog; }

    @GetMapping String list(@RequestParam(defaultValue = "") String query,
            @PageableDefault(size = 20) Pageable pageable, Model model) {
        Pageable normalized = PageablePolicy.normalize(pageable, Set.of("id", "nameService", "deadline", "active"));
        model.addAttribute("items", catalog.find(query, true, normalized)); model.addAttribute("query", query);
        return "admin/catalog/list";
    }
    @GetMapping("/new") String createForm(Model model) { model.addAttribute("form", new CatalogItemRequest("", "", null)); model.addAttribute("edit", false); return "admin/catalog/form"; }
    @PostMapping String create(@Valid @ModelAttribute("form") CatalogItemRequest form, BindingResult binding, Model model) {
        if (!binding.hasErrors()) try { catalog.create(form); return "redirect:/admin/catalog"; }
        catch (ConflictException | BusinessRuleException e) { binding.reject("catalog.create", e.getMessage()); }
        model.addAttribute("edit", false); return "admin/catalog/form";
    }
    @GetMapping("/{id}/edit") String editForm(@PathVariable Long id, Model model) { var item=catalog.getById(id); model.addAttribute("form",new CatalogItemRequest(item.name(),item.description(),item.deadlineHours())); model.addAttribute("item",item); model.addAttribute("edit",true); return "admin/catalog/form"; }
    @PostMapping("/{id}") String update(@PathVariable Long id,@Valid @ModelAttribute("form") CatalogItemRequest form,BindingResult binding,Model model){if(!binding.hasErrors())try{catalog.update(id,form);return"redirect:/admin/catalog";}catch(ConflictException | BusinessRuleException e){binding.reject("catalog.update",e.getMessage());}model.addAttribute("item",catalog.getById(id));model.addAttribute("edit",true);return"admin/catalog/form";}
    @PostMapping("/{id}/deactivate") String deactivate(@PathVariable Long id){catalog.deactivate(id);return"redirect:/admin/catalog";}
}
