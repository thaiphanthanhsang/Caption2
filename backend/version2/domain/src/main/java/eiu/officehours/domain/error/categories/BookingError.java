package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum BookingError implements ErrorCode {
    SLOT_ALREADY_CONFIRMED(9001, "This slot has already been confirmed.", FailureKind.CONFLICT),
    BOOKING_NOT_FOUND(9002, "The booking was not found.", FailureKind.NOT_FOUND),
    INVALID_BOOKING_TRANSITION(
            9003, "This booking status change is not allowed.", FailureKind.CONFLICT),
    BOOKING_NOTICE_PERIOD(
            9004, "This action is inside the required notice period.", FailureKind.INVALID_STATE),
    IDEMPOTENCY_KEY_REUSED(
            9005, "This idempotency key was used for a different request.", FailureKind.CONFLICT),
    DUPLICATE_BOOKING_REQUEST(
            9006, "You already have an active request for this slot.", FailureKind.CONFLICT),
    INVALID_BOOKING_QUERY(
            9007,
            "Invalid booking date range or sort. Use paired dates within 366 days.",
            FailureKind.INVALID_INPUT),
    INVALID_BOOKING_MEETING_URL(
            9008,
            "Use an absolute HTTPS meeting URL without credentials, at most 500 characters.",
            FailureKind.INVALID_STATE),
    BOOKING_ATTENDANCE_MISMATCH(
            9009,
            "Attendance must match the completed or no-show booking status.",
            FailureKind.INVALID_STATE),
    INVALID_IDEMPOTENCY_KEY(
            9010,
            "Idempotency-Key must contain 1 to 128 printable ASCII characters.",
            FailureKind.INVALID_INPUT),
    INVALID_BOOKING_PARTICIPANT(
            9011,
            "All booking students must be active student accounts.",
            FailureKind.INVALID_STATE),
    BOOKING_TIME_CONFLICT(
            9012,
            "A lecturer, student or group member already has a confirmed appointment at this time.",
            FailureKind.CONFLICT),
    BOOKING_CHANGED(9013, "The booking changed. Refresh and retry.", FailureKind.CONFLICT);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
