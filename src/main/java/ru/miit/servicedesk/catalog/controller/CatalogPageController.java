package ru.miit.servicedesk.catalog.controller;

import java.util.Set;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.miit.servicedesk.catalog.service.CatalogService;
import ru.miit.servicedesk.common.PageablePolicy;

@Controller
@RequestMapping("/catalog")
public class CatalogPageController {
    private final CatalogService catalog;

    public CatalogPageController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    String list(@RequestParam(defaultValue = "") String query,
            @PageableDefault(size = 20) Pageable pageable, Model model) {
        Pageable normalized = PageablePolicy.normalize(pageable, Set.of("id", "nameService", "deadline"));
        model.addAttribute("items", catalog.find(query, false, normalized));
        model.addAttribute("query", query);
        return "catalog/list";
    }
}
