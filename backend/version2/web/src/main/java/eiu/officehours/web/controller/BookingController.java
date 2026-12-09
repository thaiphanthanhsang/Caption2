package eiu.officehours.web.controller;

import eiu.officehours.application.dto.request.*;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.port.AccessIdentity;
import eiu.officehours.application.service.BookingService;
import eiu.officehours.web.AuthenticatedIdentity;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/bookings")
public class BookingController {
    private final BookingService bookingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('STUDENT')")
    public BookingResponse create(
            @AuthenticatedIdentity AccessIdentity jwt,
            @Valid @RequestBody BookingCreateRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return bookingService.create(jwt, request, key);
    }

    @GetMapping
    public PageResponse<BookingResponse> list(
            @AuthenticatedIdentity AccessIdentity jwt, @Valid @ModelAttribute BookingQuery query) {
        return bookingService.list(jwt, query);
    }

    @GetMapping("/{id}")
    public BookingResponse detail(
            @AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        return bookingService.detail(jwt, id);
    }

    @GetMapping("/{id}/timeline")
    public List<BookingTimelineResponse> timeline(
            @AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        return bookingService.timeline(jwt, id);
    }

    @GetMapping("/{id}/meeting-record")
    public BookingMeetingRecordResponse record(
            @AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        return bookingService.meetingRecord(jwt, id);
    }

    @PostMapping("/{id}/decline")
    @PreAuthorize("hasRole('LECTURER')")
    public BookingResponse decline(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) BookingReasonRequest request) {
        return bookingService.transition(jwt, id, "decline", request);
    }

    @PostMapping("/{id}/cancel")
    public BookingResponse cancel(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) BookingReasonRequest request) {
        return bookingService.transition(jwt, id, "cancel", request);
    }

    @PostMapping("/{id}/reschedule")
    @PreAuthorize("hasRole('STUDENT')")
    public BookingResponse reschedule(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @Valid @RequestBody BookingRescheduleRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return bookingService.reschedule(jwt, id, request, key);
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasRole('LECTURER')")
    public BookingResponse complete(
            @AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        return bookingService.transition(jwt, id, "complete", null);
    }

    @PostMapping("/{id}/no-show")
    @PreAuthorize("hasRole('LECTURER')")
    public BookingResponse noShow(
            @AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        return bookingService.transition(jwt, id, "no-show", null);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('LECTURER')")
    public BookingResponse updateLink(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @Valid @RequestBody BookingMeetingUrlRequest request) {
        return bookingService.updateMeetingUrl(jwt, id, request);
    }

    @PatchMapping("/{id}/meeting-record")
    @PreAuthorize("hasRole('LECTURER')")
    public BookingMeetingRecordResponse updateRecord(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @Valid @RequestBody BookingMeetingRecordRequest request) {
        return bookingService.updateMeetingRecord(jwt, id, request);
    }
}
