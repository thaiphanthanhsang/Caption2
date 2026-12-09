package eiu.officehours.web.controller;

import eiu.officehours.application.dto.request.*;
import eiu.officehours.application.dto.response.SemesterResponse;
import eiu.officehours.application.port.AccessIdentity;
import eiu.officehours.application.service.SemesterService;
import eiu.officehours.web.AuthenticatedIdentity;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/semesters")
@RequiredArgsConstructor
public class SemesterController {
    private final SemesterService semesterService;

    @GetMapping
    public List<SemesterResponse> getSemesters() {
        return semesterService.getSemesters();
    }

    @GetMapping("/active")
    public SemesterResponse getActiveSemester() {
        return semesterService.getActiveSemester();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public SemesterResponse createSemester(
            @AuthenticatedIdentity AccessIdentity jwt,
            @Valid @RequestBody SemesterCreateRequest request) {
        return semesterService.createSemester(jwt, request);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public SemesterResponse updateSemester(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @Valid @RequestBody SemesterUpdateRequest request) {
        return semesterService.updateSemester(jwt, id, request);
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public SemesterResponse activateSemester(
            @AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        return semesterService.activateSemester(jwt, id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteSemester(@AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        semesterService.deleteSemester(jwt, id);
    }
}
