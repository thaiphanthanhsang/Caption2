package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum SlotError implements ErrorCode {
    SLOT_NOT_FOUND(8001, "The slot was not found.", FailureKind.NOT_FOUND),
    SLOT_UNAVAILABLE(8002, "The slot is no longer available.", FailureKind.CONFLICT),
    INVALID_SLOT_QUERY(
            8003,
            "Use a valid ISO week or a from/to date range of at most 31 days, with supported sort"
                    + " fields.",
            FailureKind.INVALID_INPUT),
    DISCOVERY_LIMIT_EXCEEDED(
            8004,
            "Too many slots match this query. Narrow the date range or filters.",
            FailureKind.INVALID_STATE);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
