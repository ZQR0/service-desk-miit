package ru.miit.servicedesk.requests.controller;

import java.net.URI;
import java.util.List;
import java.util.Set;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.miit.servicedesk.common.PageResponse;
import ru.miit.servicedesk.common.PageablePolicy;
import ru.miit.servicedesk.requests.dto.CreateRequestRequest;
import ru.miit.servicedesk.requests.dto.RequestDto;
import ru.miit.servicedesk.requests.dto.RequestHistoryDto;
import ru.miit.servicedesk.requests.service.RequestService;

@RestController
@RequestMapping("/api/v1/requests")
public class RequestRestController {
    private static final Set<String> SORTS = Set.of("id", "createdAt", "dueAt", "status");
    private final RequestService service;

    public RequestRestController(RequestService service) {
        this.service = service;
    }

    @GetMapping
    PageResponse<RequestDto> find(Pageable pageable) {
        Pageable normalized = PageablePolicy.normalize(pageable, SORTS);
        return PageResponse.from(service.findVisible(normalized), value -> value);
    }

    @PostMapping
    ResponseEntity<RequestDto> create(@Valid @RequestBody CreateRequestRequest request) {
        RequestDto dto = service.create(request);
        return ResponseEntity.created(URI.create("/api/v1/requests/" + dto.id())).body(dto);
    }

    @GetMapping("/{id}")
    RequestDto get(@PathVariable Long id) {
        return service.getById(id);
    }

    @GetMapping("/{id}/history")
    List<RequestHistoryDto> history(@PathVariable Long id) {
        return service.getHistory(id);
    }
}
