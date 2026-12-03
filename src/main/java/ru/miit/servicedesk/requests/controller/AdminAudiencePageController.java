package ru.miit.servicedesk.requests.controller;

import jakarta.validation.Valid;
import java.util.Set;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import ru.miit.servicedesk.requests.dto.AudienceRequest;
import ru.miit.servicedesk.requests.service.AudienceService;
import ru.miit.servicedesk.common.BusinessRuleException;
import ru.miit.servicedesk.common.ConflictException;
import ru.miit.servicedesk.common.PageablePolicy;

@Controller
@RequestMapping("/admin/audiences")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAudiencePageController {
    private final AudienceService audiences;
    public AdminAudiencePageController(AudienceService audiences){this.audiences=audiences;}
    @GetMapping String list(@RequestParam(defaultValue="")String query,@PageableDefault(size=20)Pageable pageable,Model model){Pageable normalized=PageablePolicy.normalize(pageable,Set.of("id","number","active"));model.addAttribute("items",audiences.find(query,true,normalized));model.addAttribute("query",query);return"admin/audiences/list";}
    @GetMapping("/new") String createForm(Model model){model.addAttribute("form",new AudienceRequest(""));model.addAttribute("edit",false);return"admin/audiences/form";}
    @PostMapping String create(@Valid @ModelAttribute("form")AudienceRequest form,BindingResult binding,Model model){if(!binding.hasErrors())try{audiences.create(form);return"redirect:/admin/audiences";}catch(ConflictException | BusinessRuleException e){binding.reject("audience.create",e.getMessage());}model.addAttribute("edit",false);return"admin/audiences/form";}
    @GetMapping("/{id}/edit") String editForm(@PathVariable Long id,Model model){var item=audiences.getById(id);model.addAttribute("form",new AudienceRequest(item.number()));model.addAttribute("item",item);model.addAttribute("edit",true);return"admin/audiences/form";}
    @PostMapping("/{id}") String update(@PathVariable Long id,@Valid @ModelAttribute("form")AudienceRequest form,BindingResult binding,Model model){if(!binding.hasErrors())try{audiences.update(id,form);return"redirect:/admin/audiences";}catch(ConflictException | BusinessRuleException e){binding.reject("audience.update",e.getMessage());}model.addAttribute("item",audiences.getById(id));model.addAttribute("edit",true);return"admin/audiences/form";}
    @PostMapping("/{id}/deactivate") String deactivate(@PathVariable Long id){audiences.deactivate(id);return"redirect:/admin/audiences";}
}
