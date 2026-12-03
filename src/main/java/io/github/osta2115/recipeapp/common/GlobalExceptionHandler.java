package io.github.osta2115.recipeapp.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;

import static io.github.osta2115.recipeapp.common.ErrorCode.INTERNAL_ERROR;
import static io.github.osta2115.recipeapp.common.ErrorCode.VALIDATION_FAILED;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@Slf4j
@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String ERROR_CODE = "errorCode";

    @ExceptionHandler(DomainException.class)
    ProblemDetail handleDomainException(DomainException exception) {
        HttpStatus status = resolveStatus(exception);
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, exception.getMessage());
        problemDetail.setProperty(ERROR_CODE, exception.getErrorCode());
        return problemDetail;
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldViolation> errors = exception.getBindingResult()
                                               .getFieldErrors()
                                               .stream()
                                               .map(error -> new FieldViolation(error.getField(), error.getDefaultMessage()))
                                               .toList();

        ProblemDetail problemDetail = exception.getBody();
        problemDetail.setDetail(VALIDATION_FAILED.getMessage());
        problemDetail.setProperty(ERROR_CODE, VALIDATION_FAILED);
        problemDetail.setProperty("errors", errors);
        return handleExceptionInternal(exception, problemDetail, headers, status, request);
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception exception) {
        log.error("Unexpected error", exception);
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(INTERNAL_SERVER_ERROR, INTERNAL_ERROR.getMessage());
        problemDetail.setProperty(ERROR_CODE, INTERNAL_ERROR);
        return problemDetail;
    }

    private static HttpStatus resolveStatus(DomainException exception) {
        return switch (exception.getErrorCode()
                                .getErrorType()) {
            case NOT_FOUND -> NOT_FOUND;
            case CONFLICT -> CONFLICT;
            case BAD_REQUEST -> BAD_REQUEST;
            case FORBIDDEN -> FORBIDDEN;
            case INTERNAL -> INTERNAL_SERVER_ERROR;
            case UNAUTHORIZED -> UNAUTHORIZED;
        };
    }

    record FieldViolation(String field, String message) {
    }
}
