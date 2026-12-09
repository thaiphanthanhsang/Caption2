package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum BookingParticipantError implements ErrorCode {
    UNRESOLVED_PARTICIPANTS(
            10001, "Some participant emails could not be resolved.", FailureKind.INVALID_STATE),
    GROUP_CAPACITY_EXCEEDED(10002, "The group exceeds the slot capacity.", FailureKind.CONFLICT),
    INVALID_GROUP_PARTICIPANTS(
            10003,
            "Use distinct additional student emails; do not include the owner.",
            FailureKind.INVALID_STATE),
    GROUP_OWNER_CANNOT_LEAVE(
            10004,
            "The owner must cancel the booking instead of leaving the group.",
            FailureKind.INVALID_STATE),
    NOT_GROUP_BOOKING(10005, "This appointment is not a group booking.", FailureKind.INVALID_STATE);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
