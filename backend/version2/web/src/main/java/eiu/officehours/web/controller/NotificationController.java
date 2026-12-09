package eiu.officehours.web.controller;

import eiu.officehours.application.dto.request.NotificationQuery;
import eiu.officehours.application.dto.response.NotificationPageResponse;
import eiu.officehours.application.port.AccessIdentity;
import eiu.officehours.application.service.*;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.NotificationError;
import eiu.officehours.web.AuthenticatedIdentity;
import eiu.officehours.web.stream.NotificationStreamService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/notifications")
public class NotificationController {
    private final NotificationService notifications;
    private final NotificationStreamService streams;

    @GetMapping
    public NotificationPageResponse list(
            @AuthenticatedIdentity AccessIdentity jwt,
            @Valid @ModelAttribute NotificationQuery query,
            @RequestHeader(value = "Accept-Language", required = false) String language) {
        return notifications.list(jwt, query, language);
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(@AuthenticatedIdentity AccessIdentity jwt, @PathVariable UUID id) {
        notifications.read(jwt, id);
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void readAll(@AuthenticatedIdentity AccessIdentity jwt) {
        notifications.readAll(jwt);
    }

    @GetMapping(value = "/stream", produces = "text/event-stream")
    public SseEmitter stream(
            @AuthenticatedIdentity AccessIdentity jwt,
            @RequestParam(required = false) Long after,
            @RequestHeader(value = "Last-Event-ID", required = false) String lastEventId,
            @RequestHeader(value = "Accept-Language", required = false) String language) {
        if (lastEventId != null && !lastEventId.isBlank()) {
            try {
                after = Long.parseLong(lastEventId);
            } catch (NumberFormatException exception) {
                throw new AppException(NotificationError.INVALID_NOTIFICATION_CURSOR);
            }
        }
        return streams.open(jwt, after, language);
    }
}
