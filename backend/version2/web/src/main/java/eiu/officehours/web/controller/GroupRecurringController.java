package eiu.officehours.web.controller;

import eiu.officehours.application.dto.request.*;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.port.AccessIdentity;
import eiu.officehours.application.service.*;
import eiu.officehours.web.AuthenticatedIdentity;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequiredArgsConstructor
public class GroupRecurringController {
    private final BookingService bookings;
    private final RecurringBookingService recurring;

    @PostMapping("/bookings/group")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('STUDENT')")
    public BookingResponse group(
            @AuthenticatedIdentity AccessIdentity jwt,
            @Valid @RequestBody GroupBookingCreateRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return bookings.createGroup(jwt, request, key);
    }

    @PostMapping("/bookings/{id}/participants")
    @PreAuthorize("hasRole('STUDENT')")
    public BookingResponse add(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @Valid @RequestBody BookingParticipantAddRequest request) {
        return bookings.addParticipant(jwt, id, request);
    }

    @DeleteMapping("/bookings/{id}/participants/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @PathVariable UUID studentId) {
        bookings.removeParticipant(jwt, id, studentId);
    }

    @PostMapping("/bookings/recurring")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('STUDENT')")
    public RecurringSeriesResponse create(
            @AuthenticatedIdentity AccessIdentity jwt,
            @Valid @RequestBody RecurringCreateRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return recurring.create(jwt, request, key);
    }

    @GetMapping("/bookings/recurring")
    @PreAuthorize("hasRole('STUDENT')")
    public List<RecurringSeriesResponse> mine(@AuthenticatedIdentity AccessIdentity jwt) {
        return recurring.mine(jwt);
    }

    @GetMapping("/bookings/recurring/{id}")
    public RecurringSeriesResponse detail(
            @AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        return recurring.detail(jwt, id);
    }

    @DeleteMapping("/bookings/recurring/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @RequestParam(required = false) @Size(max = 255) String reason) {
        recurring.cancel(jwt, id, reason);
    }
}
