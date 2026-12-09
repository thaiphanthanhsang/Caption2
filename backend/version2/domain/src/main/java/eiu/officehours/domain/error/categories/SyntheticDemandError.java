package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum SyntheticDemandError implements ErrorCode {
    INVALID_DEMAND_CONFIG(
            15001, "The synthetic demand configuration is invalid.", FailureKind.INVALID_STATE),
    SYNTHETIC_DEMAND_NOT_FOUND(15002, "The demand dataset was not found.", FailureKind.NOT_FOUND),
    RESEARCH_WORK_LIMIT(
            15003,
            "This research workload exceeds the synchronous limit. Reduce the population or policy"
                    + " count.",
            FailureKind.INVALID_STATE);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
