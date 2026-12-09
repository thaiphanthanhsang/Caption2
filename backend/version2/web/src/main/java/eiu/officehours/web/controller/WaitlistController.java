package eiu.officehours.web.controller;

import eiu.officehours.application.dto.request.WaitlistOfferRequest;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.port.AccessIdentity;
import eiu.officehours.application.service.WaitlistService;
import eiu.officehours.web.AuthenticatedIdentity;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

@RestController
@RequiredArgsConstructor
public class WaitlistController {
    private final WaitlistService service;

    @PostMapping("/slots/{id}/waitlist")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('STUDENT')")
    public WaitlistResponse join(@AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        return service.join(jwt, id);
    }

    @GetMapping("/waitlist/me")
    @PreAuthorize("hasRole('STUDENT')")
    public List<WaitlistResponse> mine(@AuthenticatedIdentity AccessIdentity jwt) {
        return service.mine(jwt);
    }

    @DeleteMapping("/waitlist/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('STUDENT')")
    public void leave(@AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        service.leave(jwt, id);
    }

    @PostMapping("/waitlist/{id}/accept")
    @PreAuthorize("hasRole('STUDENT')")
    public BookingResponse accept(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @Valid @RequestBody WaitlistOfferRequest request) {
        return service.accept(jwt, id, request);
    }

    @PostMapping("/waitlist/{id}/decline")
    @PreAuthorize("hasRole('STUDENT')")
    public WaitlistResponse decline(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @Valid @RequestBody WaitlistOfferRequest request) {
        return service.decline(jwt, id, request);
    }

    @GetMapping("/slots/{id}/waitlist")
    @PreAuthorize("hasAnyRole('LECTURER','ADMIN')")
    public List<WaitlistQueueResponse> queue(
            @AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        return service.queue(jwt, id);
    }

    @GetMapping("/lecturers/me/slot-waitlist")
    @PreAuthorize("hasRole('LECTURER')")
    public List<SlotWaitlistResponse> mineQueue(
            @AuthenticatedIdentity AccessIdentity jwt,
            @RequestParam(required = false) UUID semesterId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return service.aggregate(jwt, null, semesterId, from, to);
    }

    @GetMapping("/lecturers/{id}/slot-waitlist")
    @PreAuthorize("hasAnyRole('LECTURER','ADMIN')")
    public List<SlotWaitlistResponse> lecturerQueue(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @RequestParam(required = false) UUID semesterId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return service.aggregate(jwt, id, semesterId, from, to);
    }

    @PostMapping("/slots/{id}/waitlist/offer-next")
    @PreAuthorize("hasAnyRole('LECTURER','ADMIN')")
    public ResponseEntity<WaitlistQueueResponse> offer(
            @AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        WaitlistQueueResponse result = service.offerNext(jwt, id);
        return result == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(result);
    }
}
