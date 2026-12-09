package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum ScheduleImportError implements ErrorCode {
    INVALID_TIMETABLE_ROW(
            6101, "The timetable batch contains invalid rows.", FailureKind.INVALID_STATE),
    IMPORT_TOO_LARGE(
            6102, "The import request exceeds the maximum body size.", FailureKind.PAYLOAD_LIMIT);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
