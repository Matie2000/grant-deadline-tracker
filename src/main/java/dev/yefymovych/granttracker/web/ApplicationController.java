package dev.yefymovych.granttracker.web;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import dev.yefymovych.granttracker.domain.ApplicationStatus;
import dev.yefymovych.granttracker.dto.ApplicationCreateRequest;
import dev.yefymovych.granttracker.dto.ApplicationResponse;
import dev.yefymovych.granttracker.dto.ApplicationUpdateRequest;
import dev.yefymovych.granttracker.dto.PageResponse;
import dev.yefymovych.granttracker.dto.TransitionRequest;
import dev.yefymovych.granttracker.service.ApplicationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping
    public PageResponse<ApplicationResponse> search(
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) Long programmeId,
            @RequestParam(required = false) String owner,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return applicationService.search(status, programmeId, owner, page, size);
    }

    @GetMapping("/{id}")
    public ApplicationResponse get(@PathVariable Long id) {
        return applicationService.get(id);
    }

    @PostMapping
    public ResponseEntity<ApplicationResponse> create(@Valid @RequestBody ApplicationCreateRequest request) {
        ApplicationResponse created = applicationService.create(request);
        return ResponseEntity.created(URI.create("/api/applications/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public ApplicationResponse update(@PathVariable Long id, @Valid @RequestBody ApplicationUpdateRequest request) {
        return applicationService.update(id, request);
    }

    @PostMapping("/{id}/transitions")
    public ApplicationResponse transition(@PathVariable Long id, @Valid @RequestBody TransitionRequest request) {
        return applicationService.transition(id, request.targetStatus());
    }
}
