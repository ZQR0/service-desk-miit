package ru.miit.servicedesk.catalog.controller;

import java.net.URI;
import java.util.Set;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.miit.servicedesk.catalog.dto.CatalogItemDto;
import ru.miit.servicedesk.catalog.dto.CatalogItemRequest;
import ru.miit.servicedesk.catalog.service.CatalogService;
import ru.miit.servicedesk.common.PageResponse;
import ru.miit.servicedesk.common.PageablePolicy;

@RestController
@RequestMapping("/api/v1/catalog")
public class CatalogRestController {
    private static final Set<String> SORTS = Set.of("id", "nameService", "deadline", "active");
    private final CatalogService service;

    public CatalogRestController(CatalogService service) { this.service = service; }

    @GetMapping
    PageResponse<CatalogItemDto> find(@RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "false") boolean includeInactive, Pageable pageable) {
        Pageable normalized = PageablePolicy.normalize(pageable, SORTS);
        return PageResponse.from(service.find(query, includeInactive, normalized), value -> value);
    }

    @GetMapping("/{id}")
    CatalogItemDto get(@PathVariable Long id) { return service.getById(id); }

    @PostMapping
    ResponseEntity<CatalogItemDto> create(@Valid @RequestBody CatalogItemRequest request) {
        CatalogItemDto dto = service.create(request);
        return ResponseEntity.created(URI.create("/api/v1/catalog/" + dto.id())).body(dto);
    }

    @PatchMapping("/{id}")
    CatalogItemDto update(@PathVariable Long id, @Valid @RequestBody CatalogItemRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> deactivate(@PathVariable Long id) {
        service.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
