package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum NotificationError implements ErrorCode {
    NOTIFICATION_NOT_FOUND(14001, "The notification was not found.", FailureKind.NOT_FOUND),
    INVALID_NOTIFICATION_CURSOR(
            14002,
            "Invalid notification cursor; reload your notification list.",
            FailureKind.INVALID_INPUT),
    NOTIFICATION_STREAM_LIMIT(
            14003,
            "Too many notification streams. Use polling and retry later.",
            FailureKind.CAPACITY_LIMIT);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
