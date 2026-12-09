package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum AvailabilityRuleError implements ErrorCode {
    AVAILABILITY_RULE_NOT_FOUND(
            7001, "The availability rule was not found.", FailureKind.NOT_FOUND),
    RULE_OUTSIDE_SEMESTER(
            7002, "The effective range must be within the semester.", FailureKind.INVALID_STATE),
    AVAILABILITY_OVERLAP(7003, "The availability overlaps an existing slot.", FailureKind.CONFLICT),
    INVALID_AVAILABILITY_RANGE(
            7004, "The end time must be after the start time.", FailureKind.INVALID_STATE),
    INVALID_SLOT_LENGTH(
            7005,
            "Slot length must fit inside the availability window.",
            FailureKind.INVALID_STATE),
    AVAILABILITY_HAS_BOOKINGS(
            7006,
            "This time has a pending or confirmed booking. Resolve the booking before blocking it.",
            FailureKind.INVALID_STATE),
    INVALID_MEETING_URL(
            7007,
            "Meeting URL must be an absolute HTTPS URL without user information, up to 500"
                    + " characters.",
            FailureKind.INVALID_STATE),
    AVAILABILITY_LIMIT_EXCEEDED(
            7008,
            "Availability exceeds the supported planning range or slot limit.",
            FailureKind.INVALID_STATE);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
