package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum ExperimentError implements ErrorCode {
    EXPERIMENT_NOT_FOUND(15101, "The experiment was not found.", FailureKind.NOT_FOUND),
    EXPERIMENT_SNAPSHOT_UNSUPPORTED(
            15102,
            "This research snapshot version or dataset hash cannot be replayed.",
            FailureKind.CONFLICT);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
