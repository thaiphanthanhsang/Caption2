package eiu.officehours.web.error;

import eiu.officehours.application.dto.response.ApiProblem;
import eiu.officehours.application.dto.response.ValidationItem;
import eiu.officehours.domain.error.*;
import eiu.officehours.domain.error.categories.*;
import eiu.officehours.infrastructure.persistence.DatabaseConflictTranslator;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.*;
import org.springframework.web.bind.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.*;

/** Chuyển exception thành cùng một JSON lỗi; không trả trực tiếp exception.getMessage() nội bộ. */
@Slf4j
@RequiredArgsConstructor
@RestControllerAdvice
public class GlobalExceptionHandler {
    private final ProblemFactory problemFactory;

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ApiProblem> handleAppException(
            AppException exception, HttpServletRequest request) {
        return createResponse(exception.getErrorCode(), request, exception.getDetails());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiProblem> handleBodyValidation(
            MethodArgumentNotValidException exception, HttpServletRequest request) {
        List<ValidationItem> errors = new ArrayList<>();
        for (ObjectError validationError : exception.getBindingResult().getAllErrors()) {
            String fieldName = validationError.getObjectName();
            if (validationError instanceof FieldError) {
                fieldName = ((FieldError) validationError).getField();
            }
            ValidationError errorCode = validationCode(validationError.getCode());
            errors.add(
                    ValidationItem.field(
                            fieldName, errorCode, validationError.getDefaultMessage()));
        }
        errors.sort(Comparator.comparing(ValidationItem::getField));
        return createResponse(ValidationError.VALIDATION_FAILED, request, Map.of("errors", errors));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiProblem> handleConstraintValidation(
            ConstraintViolationException exception, HttpServletRequest request) {
        List<ValidationItem> errors = new ArrayList<>();
        for (ConstraintViolation<?> violation : exception.getConstraintViolations()) {
            errors.add(
                    ValidationItem.field(
                            violation.getPropertyPath().toString(),
                            ValidationError.FIELD_INVALID,
                            violation.getMessage()));
        }
        return createResponse(ValidationError.VALIDATION_FAILED, request, Map.of("errors", errors));
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiProblem> handleMethodValidation(
            HandlerMethodValidationException exception, HttpServletRequest request) {
        if (exception.isForReturnValue()) {
            // Dữ liệu server trả ra sai không phải lỗi nhập liệu của người dùng.
            return createResponse(CommonError.INTERNAL_ERROR, request, null);
        }
        List<ValidationItem> errors = new ArrayList<>();
        for (ParameterValidationResult result : exception.getParameterValidationResults()) {
            String parameterName = result.getMethodParameter().getParameterName();
            if (parameterName == null) {
                parameterName = "argument";
            }
            for (MessageSourceResolvable validationError : result.getResolvableErrors()) {
                errors.add(
                        ValidationItem.field(
                                parameterName,
                                ValidationError.FIELD_INVALID,
                                validationError.getDefaultMessage()));
            }
        }
        return createResponse(ValidationError.VALIDATION_FAILED, request, Map.of("errors", errors));
    }

    @ExceptionHandler({
        MethodArgumentTypeMismatchException.class,
        MissingServletRequestParameterException.class,
        MissingRequestHeaderException.class
    })
    public ResponseEntity<ApiProblem> handleInvalidParameter(
            Exception exception, HttpServletRequest request) {
        String fieldName;
        ValidationError errorCode;
        if (exception instanceof MethodArgumentTypeMismatchException) {
            fieldName = ((MethodArgumentTypeMismatchException) exception).getName();
            errorCode = ValidationError.FIELD_INVALID;
        } else if (exception instanceof MissingServletRequestParameterException) {
            fieldName = ((MissingServletRequestParameterException) exception).getParameterName();
            errorCode = ValidationError.FIELD_REQUIRED;
        } else {
            fieldName = ((MissingRequestHeaderException) exception).getHeaderName();
            errorCode = ValidationError.FIELD_REQUIRED;
        }
        ValidationItem error = ValidationItem.field(fieldName, errorCode, errorCode.getMessage());
        return createResponse(
                ValidationError.VALIDATION_FAILED, request, Map.of("errors", List.of(error)));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiProblem> handleMalformedJson(HttpServletRequest request) {
        return createResponse(ValidationError.MALFORMED_REQUEST, request, null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiProblem> handleNotFound(HttpServletRequest request) {
        return createResponse(CommonError.RESOURCE_NOT_FOUND, request, null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiProblem> handleMethodNotAllowed(HttpServletRequest request) {
        return createResponse(CommonError.METHOD_NOT_ALLOWED, request, null);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiProblem> handleUnsupportedMediaType(HttpServletRequest request) {
        return createResponse(CommonError.UNSUPPORTED_MEDIA_TYPE, request, null);
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ApiProblem> handleNotAcceptable(HttpServletRequest request) {
        return createResponse(CommonError.NOT_ACCEPTABLE, request, null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiProblem> handleAccessDenied(HttpServletRequest request) {
        return createResponse(AuthError.ACCESS_DENIED, request, null);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiProblem> handleUnauthenticated(HttpServletRequest request) {
        return createResponse(AuthError.UNAUTHENTICATED, request, null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiProblem> handleDatabaseConflict(
            DataIntegrityViolationException exception, HttpServletRequest request) {
        ErrorCode errorCode = new DatabaseConflictTranslator().translate(exception);
        if (errorCode == null) errorCode = CommonError.DATABASE_CONFLICT;
        return createResponse(errorCode, request, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiProblem> handleUnexpectedException(
            Exception exception, HttpServletRequest request) {
        // Transaction commit may wrap a PostgreSQL exclusion failure differently.
        ErrorCode conflict = new DatabaseConflictTranslator().translate(exception);
        if (conflict != null) return createResponse(conflict, request, null);
        log.error(
                "Unhandled request failure: method={}, path={}, exception={}",
                request.getMethod(),
                request.getRequestURI(),
                exception.getClass().getName());
        return createResponse(CommonError.INTERNAL_ERROR, request, null);
    }

    private ValidationError validationCode(String annotationName) {
        if (Set.of("NotNull", "NotBlank", "NotEmpty")
                .contains(annotationName == null ? "" : annotationName)) {
            return ValidationError.FIELD_REQUIRED;
        }
        return ValidationError.FIELD_INVALID;
    }

    private ResponseEntity<ApiProblem> createResponse(
            ErrorCode errorCode, HttpServletRequest request, Map<String, ?> details) {
        ApiProblem response = problemFactory.create(errorCode, request.getRequestURI(), details);
        return ResponseEntity.status(ProblemFactory.httpStatus(errorCode))
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(response);
    }
}
