package eiu.officehours.web.controller;

import eiu.officehours.application.dto.request.*;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.port.AccessIdentity;
import eiu.officehours.application.service.ResearchService;
import eiu.officehours.web.AuthenticatedIdentity;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/research")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ResearchController {
    private final ResearchService service;

    @PostMapping("/synthetic-demand")
    @ResponseStatus(HttpStatus.CREATED)
    public SyntheticDemandResponse generate(
            @AuthenticatedIdentity AccessIdentity jwt,
            @Valid @RequestBody SyntheticDemandRequest request) {
        return service.generate(jwt, request);
    }

    @GetMapping("/synthetic-demand")
    public PageResponse<SyntheticDemandResponse> demand(
            @Valid @ModelAttribute ResearchPageQuery query) {
        return service.listDemand(query);
    }

    @GetMapping("/synthetic-demand/{id}")
    public SyntheticDataset dataset(@PathVariable UUID id) {
        return service.dataset(id);
    }

    @PostMapping("/experiments")
    @ResponseStatus(HttpStatus.CREATED)
    public ExperimentResponse create(
            @AuthenticatedIdentity AccessIdentity jwt,
            @Valid @RequestBody ExperimentCreateRequest request) {
        return service.create(jwt, request);
    }

    @GetMapping("/experiments")
    public PageResponse<ExperimentResponse> list(@Valid @ModelAttribute ResearchPageQuery query) {
        return service.list(query);
    }

    @GetMapping("/experiments/{id}")
    public ExperimentResponse detail(@PathVariable UUID id) {
        return service.detail(id);
    }

    @PostMapping("/experiments/{id}/replay")
    public ExperimentReplayResponse replay(@PathVariable UUID id) {
        return service.replay(id);
    }

    @GetMapping("/experiments/{id}/export")
    public ResponseEntity<byte[]> export(
            @PathVariable UUID id, @RequestParam(defaultValue = "json") String format) {
        byte[] body = service.export(id, format);
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=officehours-experiment-" + id + "." + format)
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .contentType(
                        MediaType.parseMediaType(
                                format.equals("csv")
                                        ? "text/csv;charset=UTF-8"
                                        : "application/json"))
                .body(body);
    }
}
