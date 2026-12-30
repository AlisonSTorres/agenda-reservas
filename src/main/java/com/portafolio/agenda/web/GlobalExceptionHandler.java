package com.portafolio.agenda.web;

import com.portafolio.agenda.application.ResourceNotFoundException;
import com.portafolio.agenda.domain.DomainRuleViolationException;
import com.portafolio.agenda.web.dto.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    ResponseEntity<ApiErrorResponse> handleNotFound(ResourceNotFoundException exception, HttpServletRequest request) {
        return response(request, HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", exception.getMessage());
    }

    @ExceptionHandler(DomainRuleViolationException.class)
    ResponseEntity<ApiErrorResponse> handleDomainRule(DomainRuleViolationException exception, HttpServletRequest request) {
        HttpStatus status = switch (exception.getCode()) {
            case "BOOKING_OVERLAP", "SERVICE_NAME_EXISTS", "INVALID_STATUS_TRANSITION",
                 "IDEMPOTENCY_KEY_REUSED" -> HttpStatus.CONFLICT;
            default -> HttpStatus.UNPROCESSABLE_ENTITY;
        };
        return response(request, status, exception.getCode(), exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiErrorResponse> handleBodyValidation(MethodArgumentNotValidException exception, HttpServletRequest request) {
        String detail = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return response(request, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", detail);
    }

    @ExceptionHandler({
            ConstraintViolationException.class,
            MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class
    })
    ResponseEntity<ApiErrorResponse> handleRequestValidation(Exception exception, HttpServletRequest request) {
        String detail = exception instanceof ConstraintViolationException
                ? exception.getMessage()
                : "La solicitud contiene datos inválidos";
        return response(request, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", detail);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiErrorResponse> handleIntegrity(DataIntegrityViolationException exception, HttpServletRequest request) {
        return response(request, HttpStatus.CONFLICT, "DATA_CONFLICT", "La operación entra en conflicto con los datos existentes");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiErrorResponse> handleUnexpected(Exception exception, HttpServletRequest request) {
        return response(request, HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Ocurrió un error inesperado");
    }

    private ResponseEntity<ApiErrorResponse> response(
            HttpServletRequest request,
            HttpStatus status,
            String code,
            String detail
    ) {
        return ResponseEntity.status(status).body(error(request, status, code, detail));
    }

    private ApiErrorResponse error(
            HttpServletRequest request,
            HttpStatus status,
            String code,
            String detail
    ) {
        Object traceId = request.getAttribute(TraceIdFilter.TRACE_ID_ATTRIBUTE);
        return new ApiErrorResponse(
                "https://api.agenda-reservas.local/problems/" + code.toLowerCase(),
                status.getReasonPhrase(),
                status.value(),
                detail,
                code,
                traceId == null ? "unknown" : traceId.toString()
        );
    }
}
