package com.example.demo.exception;

import com.example.demo.dto.ErrorResponse;
import com.example.demo.dto.FieldErrorDetail;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.exc.InvalidFormatException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<FieldErrorDetail> details = new ArrayList<>();
        ex.getBindingResult().getFieldErrors().forEach(err -> {
            String code = mapErrorCode(err.getField(), err.getCode());
            details.add(new FieldErrorDetail(err.getField(), code, err.getDefaultMessage()));
        });
        return buildError("VALIDATION_FAILED", "Dữ liệu không hợp lệ", HttpStatus.BAD_REQUEST, details);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
        List<FieldErrorDetail> details = ex.getConstraintViolations().stream()
                .map(v -> {
                    String path = v.getPropertyPath().toString();
                    String field = path.contains(".") ? path.substring(path.lastIndexOf('.') + 1) : path;
                    return new FieldErrorDetail(field, "INVALID_VALUE", v.getMessage());
                })
                .toList();
        return buildError("VALIDATION_FAILED", "Tham số truy vấn không hợp lệ", HttpStatus.BAD_REQUEST, details);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException ex) {
        if (ex.getCause() instanceof InvalidFormatException ife) {
            if (!ife.getPath().isEmpty()) {
                String field = ife.getPath().get(0).getPropertyName();
                return buildError("VALIDATION_FAILED", "Dữ liệu không hợp lệ", HttpStatus.BAD_REQUEST,
                        List.of(new FieldErrorDetail(field, "INVALID_TYPE", "Sai kiểu dữ liệu")));
            }
        }
        return buildError("MALFORMED_REQUEST", "Body không phải JSON hợp lệ hoặc rỗng", HttpStatus.BAD_REQUEST, List.of());
    }

    @ExceptionHandler(FeeConfigNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(FeeConfigNotFoundException ex) {
        return buildError("FEE_CONFIG_NOT_FOUND", ex.getMessage(), HttpStatus.NOT_FOUND, List.of());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFound(ResourceNotFoundException ex) {
        return buildError("RESOURCE_NOT_FOUND", ex.getMessage(), HttpStatus.NOT_FOUND, List.of());
    }

    @ExceptionHandler(FeeConfigUnchangedException.class)
    public ResponseEntity<ErrorResponse> handleUnchanged(FeeConfigUnchangedException ex) {
        return buildError("FEE_CONFIG_UNCHANGED", ex.getMessage(), HttpStatus.CONFLICT, List.of());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleResponseStatus(ResponseStatusException ex) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        String error = switch (status) {
            case UNAUTHORIZED -> "UNAUTHORIZED";
            case FORBIDDEN -> "FORBIDDEN";
            case NOT_FOUND -> "NOT_FOUND";
            case CONFLICT -> "CONFLICT";
            default -> "BAD_REQUEST";
        };
        String message = ex.getReason() != null ? ex.getReason() : "Yêu cầu không hợp lệ";
        return buildError(error, message, status, List.of());
    }

    // ASSUMPTION: Các handler cho AccessDenied (403) và Authentication (401) được cài đặt qua
    // AuthenticationEntryPoint và AccessDeniedHandler trong SecurityConfig trả về cùng format `ErrorResponse`.

    private String mapErrorCode(String field, String springCode) {
        if (springCode == null) return "INVALID_TYPE";
        if (springCode.equals("NotNull")) return "REQUIRED";
        if (field.equals("serviceFee") && (springCode.equals("Min") || springCode.equals("Max"))) return "OUT_OF_RANGE";
        if (field.equals("managementFee") && springCode.equals("Min")) return "MIN_VALUE";
        return "INVALID_TYPE"; // Fallback
    }

    private ResponseEntity<ErrorResponse> buildError(String error, String msg, HttpStatus status, List<FieldErrorDetail> details) {
        ErrorResponse res = new ErrorResponse(error, msg, LocalDateTime.now().toString(), details);
        return ResponseEntity.status(status).body(res);
    }
}