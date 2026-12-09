package eiu.officehours.web.controller;

import eiu.officehours.application.dto.request.*;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.port.AccessIdentity;
import eiu.officehours.application.service.*;
import eiu.officehours.web.AuthenticatedIdentity;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AllocationController {
    private final AllocationPolicyService policies;
    private final AllocationAuditService audit;
    private final WaitlistService waitlists;

    @GetMapping("/allocation-policies")
    public List<AllocationPolicyResponse> list() {
        return policies.list();
    }

    @PostMapping("/allocation-policies")
    @ResponseStatus(HttpStatus.CREATED)
    public AllocationPolicyResponse create(
            @AuthenticatedIdentity AccessIdentity jwt,
            @Valid @RequestBody AllocationPolicyCreateRequest request) {
        return policies.create(jwt, request);
    }

    @PatchMapping("/allocation-policies/{id}")
    public AllocationPolicyResponse update(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @Valid @RequestBody AllocationPolicyUpdateRequest request) {
        return policies.update(jwt, id, request);
    }

    @PostMapping("/allocation-policies/{id}/activate")
    public AllocationPolicyResponse activate(
            @AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        return policies.activate(jwt, id);
    }

    @PostMapping("/slots/{id}/run-allocation")
    public AllocationRunResponse allocate(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) AllocationTriggerRequest request) {
        return waitlists.runAllocation(jwt, id, request == null ? null : request.value());
    }

    @PostMapping("/slots/{id}/override")
    public BookingResponse override(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @Valid @RequestBody AllocationOverrideRequest request) {
        return waitlists.override(jwt, id, request);
    }

    @GetMapping("/allocation-events")
    public PageResponse<AllocationEventResponse> events(
            @Valid @ModelAttribute AllocationEventQuery query) {
        return audit.list(query);
    }

    @GetMapping("/allocation-events/{id}")
    public AllocationEventResponse event(@PathVariable UUID id) {
        return audit.detail(id);
    }

    @GetMapping("/allocation-runs/{id}")
    public AllocationRunResponse run(@PathVariable UUID id) {
        return audit.run(id);
    }

    @PostMapping("/allocation-runs/{id}/replay")
    public AllocationReplayResponse replay(@PathVariable UUID id) {
        return audit.replay(id);
    }
}
