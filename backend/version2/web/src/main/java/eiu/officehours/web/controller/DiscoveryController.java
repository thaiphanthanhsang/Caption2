package eiu.officehours.web.controller;

import eiu.officehours.application.dto.request.DiscoveryQuery;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.port.AccessIdentity;
import eiu.officehours.application.service.DiscoveryService;
import eiu.officehours.web.AuthenticatedIdentity;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequiredArgsConstructor
public class DiscoveryController {
    private final DiscoveryService discoveryService;

    @GetMapping("/lecturers")
    public PageResponse<LecturerResponse> lecturers(
            @AuthenticatedIdentity AccessIdentity jwt,
            @Valid @ModelAttribute DiscoveryQuery query,
            @RequestParam(defaultValue = "false") boolean availableOnly) {
        query.setAvailableOnly(availableOnly);
        return discoveryService.lecturers(jwt, query);
    }

    @GetMapping("/lecturers/{id}")
    public LecturerResponse lecturer(@PathVariable UUID id) {
        return discoveryService.lecturer(id);
    }

    @GetMapping("/lecturers/{id}/slots")
    public List<BookableSlotResponse> lecturerSlots(
            @AuthenticatedIdentity AccessIdentity jwt,
            @PathVariable UUID id,
            @Valid @ModelAttribute DiscoveryQuery query) {
        return discoveryService.lecturerSlots(jwt, id, query);
    }

    @GetMapping("/slots/{id}")
    public SlotDetailResponse detail(
            @AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        return discoveryService.detail(jwt, id);
    }

    @GetMapping("/slots")
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<AdminSlotResponse> slots(
            @AuthenticatedIdentity AccessIdentity jwt,
            @Valid @ModelAttribute DiscoveryQuery query) {
        return discoveryService.adminSlots(jwt, query);
    }

    @GetMapping("/users/me/suggested-slots")
    @PreAuthorize("hasRole('STUDENT')")
    public PageResponse<SuggestedSlotResponse> suggestions(
            @AuthenticatedIdentity AccessIdentity jwt,
            @Valid @ModelAttribute DiscoveryQuery query,
            @RequestParam(defaultValue = "6") int size) {
        query.setSize(size);
        return discoveryService.suggestions(jwt, query);
    }

    @GetMapping("/users/me/available-slots/today")
    @PreAuthorize("hasRole('STUDENT')")
    public List<TodayAvailabilityResponse> today(
            @AuthenticatedIdentity AccessIdentity jwt,
            @Valid @ModelAttribute DiscoveryQuery query,
            @RequestParam(defaultValue = "6") int size) {
        query.setSize(size);
        return discoveryService.today(jwt, query);
    }

    @GetMapping("/public/office-hours")
    public PageResponse<PublicSlotResponse> publicSlots(
            @Valid @ModelAttribute DiscoveryQuery query) {
        return discoveryService.publicSlots(query);
    }
}
