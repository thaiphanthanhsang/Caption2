package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum ScheduleEntryError implements ErrorCode {
    SCHEDULE_ENTRY_NOT_FOUND(6001, "The schedule entry was not found.", FailureKind.NOT_FOUND),
    SCHEDULE_CONFLICT(
            6002, "The schedule overlaps an existing commitment.", FailureKind.INVALID_STATE),
    INVALID_SCHEDULE_OWNER(
            6003,
            "Only student and lecturer accounts can own timetable entries.",
            FailureKind.INVALID_STATE),
    DUPLICATE_SCHEDULE_ENTRY(
            6004, "An entry with this day, time and subject already exists.", FailureKind.CONFLICT),
    INVALID_SCHEDULE_RANGE(
            6005, "The end time must be after the start time.", FailureKind.INVALID_STATE);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
