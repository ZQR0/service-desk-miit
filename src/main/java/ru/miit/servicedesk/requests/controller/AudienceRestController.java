package ru.miit.servicedesk.requests.controller;
import java.net.URI;
import java.util.Set;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.miit.servicedesk.common.PageResponse;
import ru.miit.servicedesk.common.PageablePolicy;
import ru.miit.servicedesk.requests.dto.AudienceDto;
import ru.miit.servicedesk.requests.dto.AudienceRequest;
import ru.miit.servicedesk.requests.service.AudienceService;

@RestController @RequestMapping("/api/v1/audiences")
public class AudienceRestController {
    private final AudienceService service;
    public AudienceRestController(AudienceService service) { this.service = service; }
    @GetMapping PageResponse<AudienceDto> find(@RequestParam(defaultValue="") String query,
            @RequestParam(defaultValue="false") boolean includeInactive, Pageable pageable) {
        Pageable p = PageablePolicy.normalize(pageable, Set.of("id", "number", "active"));
        return PageResponse.from(service.find(query, includeInactive, p), value -> value);
    }
    @GetMapping("/{id}") AudienceDto get(@PathVariable Long id) { return service.getById(id); }
    @PostMapping ResponseEntity<AudienceDto> create(@Valid @RequestBody AudienceRequest request) {
        AudienceDto dto = service.create(request); return ResponseEntity.created(URI.create("/api/v1/audiences/" + dto.id())).body(dto);
    }
    @PatchMapping("/{id}") AudienceDto update(@PathVariable Long id, @Valid @RequestBody AudienceRequest request) { return service.update(id, request); }
    @DeleteMapping("/{id}") ResponseEntity<Void> deactivate(@PathVariable Long id) { service.deactivate(id); return ResponseEntity.noContent().build(); }
}
