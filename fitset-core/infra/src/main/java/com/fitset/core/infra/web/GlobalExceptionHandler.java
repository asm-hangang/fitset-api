package com.fitset.core.infra.web;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetServerErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.common.exception.errorcode.ErrorCode;
import com.fitset.core.domain.common.exception.errorcode.ErrorType;
import com.fitset.core.domain.common.exception.errorcode.ServerErrorCode;
import com.fitset.core.infra.slack.SlackErrorNotifier;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final SlackErrorNotifier slackErrorNotifier;

    @ExceptionHandler(FitsetClientErrorException.class)
    public ResponseEntity<ApiError> handleClientError(FitsetClientErrorException e) {
        return clientError(e.getErrorCode(), List.of(), e);
    }

    @ExceptionHandler(FitsetServerErrorException.class)
    public ResponseEntity<ApiError> handleServerError(FitsetServerErrorException e, HttpServletRequest request) {
        return serverError(e.getErrorCode(), e, request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException e) {
        List<FieldErrorDetail> details = e.getBindingResult().getFieldErrors().stream()
                .map(FieldErrorDetail::from)
                .toList();
        return clientError(ClientErrorCode.INVALID_REQUEST, details, e);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiError> handleMethodValidation(HandlerMethodValidationException e) {
        List<FieldErrorDetail> details = e.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> FieldErrorDetail.from(result, error)))
                .toList();
        return clientError(ClientErrorCode.INVALID_REQUEST, details, e);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        List<FieldErrorDetail> details = List.of(
                FieldErrorDetail.of(e.getName(), e.getValue(), "값의 형식이 올바르지 않습니다."));
        return clientError(ClientErrorCode.INVALID_REQUEST, details, e);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> handleMissingParameter(MissingServletRequestParameterException e) {
        List<FieldErrorDetail> details = List.of(
                FieldErrorDetail.of(e.getParameterName(), null, "필수 파라미터입니다."));
        return clientError(ClientErrorCode.INVALID_REQUEST, details, e);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableBody(HttpMessageNotReadableException e) {
        return clientError(ClientErrorCode.INVALID_REQUEST, List.of(), e);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception e, HttpServletRequest request) {
        if (e instanceof ErrorResponse errorResponse) {
            HttpStatusCode status = errorResponse.getStatusCode();
            String code = (status instanceof HttpStatus httpStatus) ? httpStatus.name() : "ERROR";
            String detail = errorResponse.getBody().getDetail();
            log.warn("[{}] {}", code, e.getMessage());
            return ResponseEntity.status(status)
                    .body(new ApiError(code, detail != null ? detail : code, List.of()));
        }
        return serverError(ServerErrorCode.INTERNAL_ERROR, e, request);
    }

    private ResponseEntity<ApiError> clientError(ErrorCode code, List<FieldErrorDetail> details, Exception e) {
        log.warn("[{}] {}", code.name(), e.getMessage());
        return ResponseEntity.status(toHttpStatus(code.getType()))
                .body(new ApiError(code.name(), code.getMessage(), details));
    }

    private ResponseEntity<ApiError> serverError(ErrorCode code, Exception e, HttpServletRequest request) {
        log.error("[{}] {}", code.name(), e.getMessage(), e);
        slackErrorNotifier.notify(code, e, request);
        return ResponseEntity.status(toHttpStatus(code.getType()))
                .body(new ApiError(code.name(), code.getMessage(), List.of()));
    }

    private HttpStatus toHttpStatus(ErrorType type) {
        return switch (type) {
            case INVALID_INPUT -> HttpStatus.BAD_REQUEST;
            case UNAUTHENTICATED -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case INTERNAL -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}
