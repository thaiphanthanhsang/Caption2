package eiu.officehours.domain.error;

import java.util.Map;

/** Service ném lỗi nghiệp vụ; GlobalExceptionHandler chuyển thành HTTP status và JSON tương ứng. */
public class AppException extends RuntimeException {
    private final ErrorCode errorCode;
    private final Map<String, ?> details;

    public AppException(ErrorCode errorCode) {
        this(errorCode, null);
    }

    public AppException(ErrorCode errorCode, Map<String, ?> details) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
        this.details = details == null ? null : Map.copyOf(details);
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public Map<String, ?> getDetails() {
        return details;
    }
}
