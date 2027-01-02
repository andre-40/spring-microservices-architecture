package com.estudo.orderservice.exception;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;
import java.util.Objects;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionHandler {

    @ExceptionHandler(ProductIntegrationException.class)
    public ProblemDetail handleProductIntegration(ProductIntegrationException exception) {
        HttpStatus status = switch (exception.getReason()) {
            case PRODUCT_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case SERVICE_UNAVAILABLE, CIRCUIT_OPEN -> HttpStatus.SERVICE_UNAVAILABLE;
            case TIMEOUT -> HttpStatus.GATEWAY_TIMEOUT;
            case INVALID_RESPONSE, REQUEST_FAILED -> HttpStatus.BAD_GATEWAY;
        };

        return problem(status, exception.getReason().name(), exception.getMessage());
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ProblemDetail handleMethodValidation(HandlerMethodValidationException exception) {
        if (exception.isForReturnValue()) {
            return problem(HttpStatus.INTERNAL_SERVER_ERROR, "RESPONSE_VALIDATION_FAILED",
                    "Response validation failed");
        }

        var violations = exception.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> new Violation(
                                Objects.requireNonNullElse(result.getMethodParameter().getParameterName(),
                                        "arg" + result.getMethodParameter().getParameterIndex()),
                                Objects.requireNonNullElse(error.getDefaultMessage(), "Invalid value"))))
                .toList();

        return invalidRequest(violations);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleBodyValidation(MethodArgumentNotValidException exception) {
        var violations = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new Violation(error.getField(),
                        Objects.requireNonNullElse(error.getDefaultMessage(), "Invalid value")))
                .toList();

        return invalidRequest(violations);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return invalidRequest(List.of(new Violation(exception.getName(), "Invalid parameter type")));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ProblemDetail handleMissingParameter(MissingServletRequestParameterException exception) {
        return invalidRequest(List.of(new Violation(exception.getParameterName(), "Required parameter is missing")));
    }

    private ProblemDetail invalidRequest(List<Violation> violations) {
        var problem = problem(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request validation failed");
        problem.setProperty("violations", violations);
        return problem;
    }

    private ProblemDetail problem(HttpStatus status, String code, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(status.getReasonPhrase());
        problem.setProperty("code", code);
        return problem;
    }

    private record Violation(String field, String message) {}
}
