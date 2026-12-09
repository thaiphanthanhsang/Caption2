package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.*;

@Getter
@RequiredArgsConstructor
public enum AnalyticsError implements ErrorCode {
    INVALID_REPORT_RANGE(16001, "Use paired dates within 366 days.", FailureKind.INVALID_INPUT),
    REPORT_LIMIT_EXCEEDED(
            16002, "This report exceeds the pilot population limit.", FailureKind.INVALID_STATE);
    private final int code;
    private final String message;
    private final FailureKind kind;

    public String getError() {
        return name();
    }
}
