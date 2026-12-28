package edu.sst.homerepairservicehub.exception;

import edu.sst.homerepairservicehub.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidNullException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(CustomerProfileNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleCustomerProfileNotFound(
            CustomerProfileNotFoundException ex, HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(RepairRequestNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleRepairRequestNotFound(
            RepairRequestNotFoundException ex, HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(DuplicateCustomerProfileEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateCustomerProfileEmail(
            DuplicateCustomerProfileEmailException ex, HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, ex.getMessage(), request, Map.of("email", ex.getMessage()));
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(
            InvalidRequestException ex, HttpServletRequest request) {
        Map<String, String> errors = ex.getField() == null ? Map.of() : Map.of(ex.getField(), ex.getMessage());
        return error(HttpStatus.BAD_REQUEST, ex.getMessage(), request, errors);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBodyValidation(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError field : ex.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(field.getField(), Objects.toString(field.getDefaultMessage(), "Invalid value"));
        }
        return error(HttpStatus.BAD_REQUEST, "Request body validation failed", request, errors);
    }

    @ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class})
    public ResponseEntity<ErrorResponse> handleParameterValidation(Exception ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (ex instanceof ConstraintViolationException violations) {
            for (var violation : violations.getConstraintViolations()) {
                String path = violation.getPropertyPath().toString();
                errors.putIfAbsent(path.substring(path.lastIndexOf('.') + 1), violation.getMessage());
            }
        } else if (ex instanceof HandlerMethodValidationException validation) {
            if (validation.isForReturnValue()) {
                return catchAll(ex, request);
            }
            for (var result : validation.getParameterValidationResults()) {
                String parameter = result.getMethodParameter().getParameterName();
                for (var failure : result.getResolvableErrors()) {
                    String name = failure instanceof FieldError field ? field.getField() : parameter;
                    errors.putIfAbsent(Objects.toString(name, "parameter"),
                            Objects.toString(failure.getDefaultMessage(), "Invalid value"));
                }
            }
        }
        return error(HttpStatus.BAD_REQUEST, "Request validation failed", request, errors);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<ErrorResponse> handleMalformedRequest(Exception ex, HttpServletRequest request) {
        if (ex instanceof MissingServletRequestParameterException missing) {
            return error(HttpStatus.BAD_REQUEST, "Missing request parameter", request,
                    Map.of(missing.getParameterName(), "Required parameter is missing"));
        }
        if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
            return error(HttpStatus.BAD_REQUEST, "Invalid parameter type", request,
                    Map.of(mismatch.getName(), "Invalid parameter type"));
        }
        Map<String, String> errors = new LinkedHashMap<>();
        if (ex.getCause() instanceof InvalidNullException invalid && invalid.getPropertyName() != null) {
            errors.put(invalid.getPropertyName().getSimpleName(), "Must not be null");
        } else if (ex.getCause() instanceof JacksonException json) {
            StringBuilder path = new StringBuilder();
            for (var ref : json.getPath()) {
                if (ref.getPropertyName() != null) {
                    if (!path.isEmpty()) path.append('.');
                    path.append(ref.getPropertyName());
                } else if (ref.getIndex() >= 0) {
                    path.append('[').append(ref.getIndex()).append(']');
                }
            }
            if (!path.isEmpty()) errors.put(path.toString(), "Invalid value");
        }
        return error(HttpStatus.BAD_REQUEST, "Malformed or missing request body", request, errors);
    }

    @ExceptionHandler({HttpRequestMethodNotSupportedException.class, HttpMediaTypeNotSupportedException.class,
            HttpMediaTypeNotAcceptableException.class, NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ErrorResponse> handleFrameworkError(Exception ex, HttpServletRequest request) {
        var failure = (org.springframework.web.ErrorResponse) ex;
        var status = HttpStatus.valueOf(failure.getStatusCode().value());
        return ResponseEntity.status(status).headers(failure.getHeaders()).contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorResponse(status.value(), status.getReasonPhrase(), request.getRequestURI(), Map.of()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> catchAll(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error handling {} {}", request.getMethod(), request.getRequestURI(), ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", request, Map.of());
    }

    private ResponseEntity<ErrorResponse> error(HttpStatus status, String message,
            HttpServletRequest request, Map<String, String> errors) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorResponse(status.value(), message, request.getRequestURI(), errors));
    }
}
