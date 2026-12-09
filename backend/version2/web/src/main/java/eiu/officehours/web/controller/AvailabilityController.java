package eiu.officehours.web.controller;

import eiu.officehours.application.dto.request.*;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.port.AccessIdentity;
import eiu.officehours.application.service.AvailabilityService;
import eiu.officehours.web.AuthenticatedIdentity;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequiredArgsConstructor
public class AvailabilityController {
    private final AvailabilityService availabilityService;

    @GetMapping("/lecturers/{lecturerId}/availability-rules")
    public List<AvailabilityRuleResponse> getRules(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID lecturerId,
            @RequestParam(required = false) UUID semesterId) {
        return availabilityService.getRules(jwt, lecturerId, semesterId);
    }

    @PostMapping("/lecturers/{lecturerId}/availability-rules")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('LECTURER','ADMIN')")
    public AvailabilityRuleResponse createRule(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID lecturerId,
            @Valid @RequestBody AvailabilityRuleCreateRequest request) {
        return availabilityService.createRule(jwt, lecturerId, request);
    }

    @PatchMapping("/availability-rules/{id}")
    @PreAuthorize("hasAnyRole('LECTURER','ADMIN')")
    public AvailabilityRuleResponse updateRule(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @Valid @RequestBody AvailabilityRuleUpdateRequest request) {
        return availabilityService.updateRule(jwt, id, request);
    }

    @DeleteMapping("/availability-rules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('LECTURER','ADMIN')")
    public void deleteRule(@AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        availabilityService.deleteRule(jwt, id);
    }

    @GetMapping("/lecturers/{lecturerId}/availability-exceptions")
    public List<AvailabilityExceptionResponse> getExceptions(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID lecturerId,
            @RequestParam(required = false) UUID semesterId) {
        return availabilityService.getExceptions(jwt, lecturerId, semesterId);
    }

    @PostMapping("/lecturers/{lecturerId}/availability-exceptions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('LECTURER','ADMIN')")
    public AvailabilityExceptionResponse createException(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID lecturerId,
            @Valid @RequestBody AvailabilityExceptionCreateRequest request) {
        return availabilityService.createException(jwt, lecturerId, request);
    }

    @DeleteMapping("/availability-exceptions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('LECTURER','ADMIN')")
    public void deleteException(@AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        availabilityService.deleteException(jwt, id);
    }

    @PostMapping("/lecturers/{lecturerId}/availability-rules/regenerate")
    @PreAuthorize("hasAnyRole('LECTURER','ADMIN')")
    public SlotRegenerationResponse regenerate(
            @AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID lecturerId) {
        return availabilityService.regenerate(jwt, lecturerId);
    }
}
