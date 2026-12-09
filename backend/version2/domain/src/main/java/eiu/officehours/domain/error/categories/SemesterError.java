package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum SemesterError implements ErrorCode {
    SEMESTER_NOT_FOUND(5001, "The semester was not found.", FailureKind.NOT_FOUND),
    INVALID_SEMESTER_RANGE(
            5002, "The semester end must be after its start.", FailureKind.INVALID_STATE),
    ACTIVE_SEMESTER_NOT_FOUND(5003, "There is no active semester.", FailureKind.NOT_FOUND),
    SEMESTER_HAS_DEPENDENCIES(
            5004,
            "This semester has dependent data; its dates cannot be changed and it cannot be"
                    + " deleted.",
            FailureKind.CONFLICT);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
