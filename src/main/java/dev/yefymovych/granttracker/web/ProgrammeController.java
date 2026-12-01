package dev.yefymovych.granttracker.web;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import dev.yefymovych.granttracker.domain.ProgrammeStatus;
import dev.yefymovych.granttracker.dto.ProgrammeRequest;
import dev.yefymovych.granttracker.dto.ProgrammeResponse;
import dev.yefymovych.granttracker.service.ProgrammeService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/programmes")
public class ProgrammeController {

    private final ProgrammeService programmeService;

    public ProgrammeController(ProgrammeService programmeService) {
        this.programmeService = programmeService;
    }

    @GetMapping
    public List<ProgrammeResponse> list(@RequestParam(required = false) ProgrammeStatus status) {
        return programmeService.list(status);
    }

    @GetMapping("/{id}")
    public ProgrammeResponse get(@PathVariable Long id) {
        return programmeService.get(id);
    }

    @PostMapping
    public ResponseEntity<ProgrammeResponse> create(@Valid @RequestBody ProgrammeRequest request) {
        ProgrammeResponse created = programmeService.create(request);
        return ResponseEntity.created(URI.create("/api/programmes/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public ProgrammeResponse update(@PathVariable Long id, @Valid @RequestBody ProgrammeRequest request) {
        return programmeService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        programmeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
