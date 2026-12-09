package eiu.officehours.domain.error;

import eiu.officehours.domain.error.categories.ValidationError;

import java.util.*;

/** Gom các lỗi nghiệp vụ độc lập để client sửa một lần, không phải gọi lại nhiều lần. */
public class BusinessValidationException extends AppException {
    public BusinessValidationException(List<AppException> errors) {
        super(selectErrorCode(errors), createDetails(errors));
    }

    private static ErrorCode selectErrorCode(List<AppException> errors) {
        if (errors == null || errors.isEmpty()) {
            throw new IllegalArgumentException("At least one error is required");
        }
        if (errors.size() == 1) {
            return errors.get(0).getErrorCode();
        }
        return ValidationError.MULTIPLE_ERRORS;
    }

    private static Map<String, ?> createDetails(List<AppException> errors) {
        if (errors.size() == 1) {
            return errors.get(0).getDetails();
        }
        List<Map<String, Object>> items = new ArrayList<>();
        for (AppException exception : errors) {
            ErrorCode errorCode = exception.getErrorCode();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("code", errorCode.getCode());
            item.put("error", errorCode.getError());
            item.put("message", errorCode.getMessage());
            if (exception.getDetails() != null) {
                item.put("context", exception.getDetails());
            }
            items.add(item);
        }
        return Map.of("errors", items);
    }
}
