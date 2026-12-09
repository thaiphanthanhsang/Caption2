package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum AvailabilityExceptionError implements ErrorCode {
    AVAILABILITY_EXCEPTION_NOT_FOUND(
            7101, "The availability exception was not found.", FailureKind.NOT_FOUND),
    EXCEPTION_OUTSIDE_SEMESTER(
            7102,
            "The exception date must be inside the selected semester.",
            FailureKind.INVALID_STATE),
    BLOCK_MEETING_URL_NOT_ALLOWED(
            7103, "A BLOCK exception cannot have a meeting URL.", FailureKind.INVALID_STATE),
    BLOCK_CAPACITY_NOT_ALLOWED(
            7104, "A BLOCK exception must use capacity 1.", FailureKind.INVALID_STATE);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
