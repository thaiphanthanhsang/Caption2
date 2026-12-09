package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum AllocationPolicyError implements ErrorCode {
    ALLOCATION_POLICY_NOT_FOUND(
            13001, "The allocation policy was not found.", FailureKind.NOT_FOUND),
    INVALID_POLICY_CONFIG(
            13002, "The allocation policy configuration is invalid.", FailureKind.INVALID_STATE),
    SLOT_NOT_FREE(13003, "The slot must be free before allocation.", FailureKind.CONFLICT),
    ALLOCATION_POLICY_EXISTS(
            13004,
            "This fixed policy name already exists. Edit its configuration instead.",
            FailureKind.CONFLICT),
    NO_ACTIVE_ALLOCATION_POLICY(
            13005, "Activate a policy before allocation.", FailureKind.CONFLICT),
    INVALID_ALLOCATION_QUERY(
            13006, "Use paired timestamps within 366 days.", FailureKind.INVALID_INPUT),
    ALLOCATION_RUN_NOT_FOUND(13007, "The allocation run was not found.", FailureKind.NOT_FOUND),
    ALLOCATION_REPLAY_UNSUPPORTED(
            13008, "This historical run has no replayable policy snapshot.", FailureKind.CONFLICT),
    ALLOCATION_OVERRIDE_CONFLICT(
            13009,
            "This fulfilled entry cannot be reassigned. Reload the slot.",
            FailureKind.CONFLICT);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
