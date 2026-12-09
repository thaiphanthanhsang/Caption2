package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum RecurringBookingError implements ErrorCode {
    RECURRING_SERIES_NOT_FOUND(11001, "The recurring series was not found.", FailureKind.NOT_FOUND),
    INVALID_RECURRING_PATTERN(
            11002,
            "Use a valid semester, weekday and HH:mm interval within 106 weeks.",
            FailureKind.INVALID_STATE),
    RECURRING_PATTERN_EXISTS(
            11003, "An active series already uses this weekly pattern.", FailureKind.CONFLICT),
    RECURRING_NO_OCCURRENCES(
            11004,
            "No future bookable occurrences match this weekly pattern.",
            FailureKind.INVALID_STATE),
    RECURRING_LIMIT_EXCEEDED(
            11005,
            "Too many recurring series. Contact an administrator.",
            FailureKind.INVALID_STATE);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
