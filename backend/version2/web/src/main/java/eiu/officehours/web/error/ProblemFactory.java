package eiu.officehours.web.error;

import eiu.officehours.application.dto.response.ApiProblem;
import eiu.officehours.domain.error.*;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Map;

/** Tạo cùng một cấu trúc lỗi cho controller và Spring Security. */
@Component
@RequiredArgsConstructor
public class ProblemFactory {
    private final Clock clock;

    public ApiProblem create(ErrorCode code, String path, Map<String, ?> details) {
        return new ApiProblem(
                httpStatus(code).value(),
                code.getCode(),
                code.getError(),
                code.getMessage(),
                path,
                clock.instant(),
                details);
    }

    public static org.springframework.http.HttpStatus httpStatus(ErrorCode code) {
        return org.springframework.http.HttpStatus.valueOf(
                switch (code.getKind()) {
                    case INVALID_INPUT -> 400;
                    case INVALID_STATE -> 422;
                    case NOT_FOUND -> 404;
                    case CONFLICT -> 409;
                    case FORBIDDEN -> 403;
                    case UNAUTHENTICATED -> 401;
                    case CAPACITY_LIMIT -> 429;
                    case PAYLOAD_LIMIT -> 413;
                    case UNEXPECTED -> 500;
                    case UNSUPPORTED_OPERATION -> 405;
                    case UNSUPPORTED_FORMAT -> 415;
                    case UNAVAILABLE_FORMAT -> 406;
                });
    }
}
