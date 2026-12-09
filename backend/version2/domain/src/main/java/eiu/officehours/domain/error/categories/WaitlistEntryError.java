package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum WaitlistEntryError implements ErrorCode {
    WAITLIST_ENTRY_NOT_FOUND(12001, "The waitlist entry was not found.", FailureKind.NOT_FOUND),
    OFFER_EXPIRED(12002, "This offer has expired.", FailureKind.CONFLICT),
    ALREADY_WAITLISTED(12003, "You are already on this waitlist.", FailureKind.CONFLICT),
    INVALID_WAITLIST_TRANSITION(
            12004, "This waitlist state change is not allowed.", FailureKind.CONFLICT),
    WAITLIST_OFFER_CHANGED(
            12005,
            "This offer changed. Reload your waitlist before responding.",
            FailureKind.CONFLICT),
    WAITLIST_SLOT_NOT_CONTENDED(
            12006, "This slot is open. Request a booking instead.", FailureKind.CONFLICT),
    WAITLIST_QUEUE_LIMIT(
            12007, "This slot has reached the pilot queue limit.", FailureKind.INVALID_STATE),
    WAITLIST_CHANGED(
            12008, "The queue changed while processing. Please retry.", FailureKind.CONFLICT),
    INVALID_WAITLIST_RANGE(12009, "Use paired dates within 31 days.", FailureKind.INVALID_INPUT),
    WAITLIST_QUERY_LIMIT(
            12010, "Too many queued slots. Narrow the date range.", FailureKind.INVALID_STATE);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
