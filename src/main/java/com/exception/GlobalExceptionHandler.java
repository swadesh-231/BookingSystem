package com.exception;

import com.dto.error.ApiError;
import com.dto.error.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.Clock;
import java.util.List;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String VALIDATION_FAILED = "Validation failed";
    private static final String INVALID_VALUE = "is not a valid value";
    private static final String PAYMENT_FAILED = "The payment could not be started. Please try again";
    private static final String UNEXPECTED_ERROR = "Something went wrong";

    private final Clock clock;

    @ExceptionHandler(ResourceNotFoundException.class)
    ResponseEntity<Object> handleNotFound(ResourceNotFoundException exception) {
        return respond(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    ResponseEntity<Object> handleConflict(ConflictException exception) {
        return respond(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(InvalidWebhookException.class)
    ResponseEntity<Object> handleInvalidWebhook(InvalidWebhookException exception) {
        return respond(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(PaymentGatewayException.class)
    ResponseEntity<Object> handlePaymentGateway(PaymentGatewayException exception) {
        log.error("Payment provider call failed", exception);
        return respond(HttpStatus.BAD_GATEWAY, PAYMENT_FAILED);
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<Object> handleAuthentication(AuthenticationException exception) {
        return respond(HttpStatus.UNAUTHORIZED, exception.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<Object> handleAccessDenied(AccessDeniedException exception) {
        return respond(HttpStatus.FORBIDDEN, exception.getMessage());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception exception) {
        log.error("Unhandled exception", exception);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, UNEXPECTED_ERROR);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        List<String> subErrors = exception.getAllErrors().stream()
                .map(error -> describe(error.getObjectName(), error))
                .sorted()
                .toList();
        return respond(status, headers, VALIDATION_FAILED, subErrors);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException exception,
                                                                            HttpHeaders headers, HttpStatusCode status,
                                                                            WebRequest request) {
        List<String> subErrors = exception.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> describe(result.getMethodParameter().getParameterName(), error)))
                .sorted()
                .toList();
        return respond(status, headers, VALIDATION_FAILED, subErrors);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, @Nullable Object body,
                                                             HttpHeaders headers, HttpStatusCode status,
                                                             WebRequest request) {
        if (status.is5xxServerError()) {
            log.error("Request failed", exception);
            return respond(status, headers, UNEXPECTED_ERROR, List.of());
        }
        return respond(status, headers, detailOf(exception, body, request), List.of());
    }

    private @Nullable String detailOf(Exception exception, @Nullable Object body, WebRequest request) {
        if (body instanceof ProblemDetail problem) {
            return problem.getDetail();
        }
        return exception instanceof ErrorResponse errorResponse
                ? errorResponse.updateAndGetBody(getMessageSource(), request.getLocale()).getDetail()
                : null;
    }

    private String describe(@Nullable String source, MessageSourceResolvable error) {
        if (error instanceof FieldError fieldError) {
            return fieldError.getField() + ": "
                    + (fieldError.isBindingFailure() ? INVALID_VALUE : fieldError.getDefaultMessage());
        }
        return source + ": " + error.getDefaultMessage();
    }

    private ResponseEntity<Object> respond(HttpStatus status, String message) {
        return respond(status, HttpHeaders.EMPTY, message, List.of());
    }

    private ResponseEntity<Object> respond(HttpStatusCode status, HttpHeaders headers, @Nullable String message,
                                           List<String> subErrors) {
        ApiError error = new ApiError(HttpStatus.valueOf(status.value()).name(), message, subErrors);
        return ResponseEntity.status(status)
                .headers(headers)
                .contentType(MediaType.APPLICATION_JSON)
                .body(ApiResponse.failure(clock.instant(), error));
    }
}
