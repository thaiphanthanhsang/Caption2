package eiu.officehours.web.controller;

import eiu.officehours.application.dto.request.*;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.port.AccessIdentity;
import eiu.officehours.application.service.*;
import eiu.officehours.domain.enums.UserRole;
import eiu.officehours.web.AuthenticatedIdentity;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import tools.jackson.databind.JsonNode;

import java.util.*;

@RestController
@RequiredArgsConstructor
public class ScheduleController {
    private final ScheduleService scheduleService;
    private final ScheduleImportService scheduleImportService;

    @GetMapping("/users/me/schedule-entries")
    @PreAuthorize("hasAnyRole('STUDENT','LECTURER')")
    public List<ScheduleBlockResponse> getMyEntries(
            @AuthenticatedIdentity AccessIdentity jwt,
            @RequestParam(required = false) UUID semesterId) {
        return scheduleService.getEntries(jwt, null, semesterId);
    }

    @GetMapping("/users/{userId}/schedule-entries")
    public List<ScheduleBlockResponse> getOwnerEntries(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID userId,
            @RequestParam(required = false) UUID semesterId) {
        return scheduleService.getEntries(jwt, userId, semesterId);
    }

    @PostMapping("/users/me/schedule-entries")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('STUDENT','LECTURER')")
    public ScheduleBlockResponse createMyEntry(
            @AuthenticatedIdentity AccessIdentity jwt,
            @Valid @RequestBody ScheduleEntryRequest request) {
        return scheduleService.createEntry(jwt, null, request);
    }

    @PostMapping("/users/{userId}/schedule-entries")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ScheduleBlockResponse createOwnerEntry(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID userId,
            @Valid @RequestBody ScheduleEntryRequest request) {
        return scheduleService.createEntry(jwt, userId, request);
    }

    @PatchMapping("/schedule-entries/{id}")
    public ScheduleBlockResponse updateEntry(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @Valid @RequestBody ScheduleEntryUpdateRequest request) {
        return scheduleService.updateEntry(jwt, id, request);
    }

    @DeleteMapping("/schedule-entries/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEntry(@AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        scheduleService.deleteEntry(jwt, id);
    }

    @PostMapping("/users/me/schedule-entries/batch")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('STUDENT','LECTURER')")
    public ScheduleBatchResponse importMyBatch(
            @AuthenticatedIdentity AccessIdentity jwt, @RequestBody JsonNode body) {
        return scheduleImportService.importBatch(jwt, null, body);
    }

    @PostMapping("/users/{userId}/schedule-entries/batch")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ScheduleBatchResponse importOwnerBatch(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID userId,
            @RequestBody JsonNode body) {
        return scheduleImportService.importBatch(jwt, userId, body);
    }

    @DeleteMapping("/users/me/schedule-entries/imported")
    @PreAuthorize("hasAnyRole('STUDENT','LECTURER')")
    public DeletedCountResponse clearMyImports(
            @AuthenticatedIdentity AccessIdentity jwt, @RequestParam UUID semesterId) {
        return scheduleService.clearImported(jwt, null, semesterId);
    }

    @DeleteMapping("/users/{userId}/schedule-entries/imported")
    @PreAuthorize("hasRole('ADMIN')")
    public DeletedCountResponse clearOwnerImports(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID userId,
            @RequestParam UUID semesterId) {
        return scheduleService.clearImported(jwt, userId, semesterId);
    }

    @GetMapping("/users/me/schedule-imports")
    @PreAuthorize("hasAnyRole('STUDENT','LECTURER')")
    public List<ScheduleImportResponse> getMyHistory(
            @AuthenticatedIdentity AccessIdentity jwt,
            @RequestParam(required = false) UUID semesterId) {
        return scheduleImportService.getOwnerHistory(jwt, null, semesterId);
    }

    @GetMapping("/users/{userId}/schedule-imports")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ScheduleImportResponse> getOwnerHistory(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID userId,
            @RequestParam(required = false) UUID semesterId) {
        return scheduleImportService.getOwnerHistory(jwt, userId, semesterId);
    }

    @GetMapping("/schedule-entries")
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<AdminScheduleEntryResponse> getAllEntries(
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) UUID semesterId,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) @Size(max = 100) String department,
            @PageableDefault(size = 20) Pageable pageable) {
        return scheduleService.getAllEntries(
                userId,
                semesterId,
                role,
                department,
                eiu.officehours.infrastructure.persistence.Paging.from(pageable));
    }

    @GetMapping("/schedule-imports")
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<ScheduleImportResponse> getAllHistory(
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) UUID semesterId,
            @PageableDefault(size = 20) Pageable pageable) {
        return scheduleImportService.getAllHistory(
                userId,
                semesterId,
                eiu.officehours.infrastructure.persistence.Paging.from(pageable));
    }
}
