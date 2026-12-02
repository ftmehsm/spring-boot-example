package com.example.auth.exception;

import com.example.auth.dto.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // مدیریت خطاهای اعتبارسنجی
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(
            MethodArgumentNotValidException ex) {

        String message = ex.getBindingResult()
                .getFieldErrors()
                .get(0)
                .getDefaultMessage();

        ErrorResponse error = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                message
        );

        return ResponseEntity.badRequest().body(error);
    }

    // مدیریت خطاهای مربوط به وضعیت HTTP
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleResponseStatusException(
            ResponseStatusException ex) {

        HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());

        ErrorResponse error = new ErrorResponse(
                status.value(),
                ex.getReason()
        );

        return ResponseEntity.status(status).body(error);
    }

    @ExceptionHandler(HttpClientErrorException.class)
    public ResponseEntity<Map<String, String>> handleHttpClientError(
            HttpClientErrorException ex) {

        Map<String, String> response = new HashMap<>();

        response.put("error", "Keycloak request failed");
        response.put("message", ex.getStatusCode() == HttpStatus.BAD_REQUEST
                ? "Refresh token is invalid or expired"
                : "Authentication request failed");

        return ResponseEntity
                .status(ex.getStatusCode())
                .body(response);
    }

//    @ExceptionHandler(RestClientException.class)
//    public ResponseEntity<ErrorResponse> handleKeycloakException(
//            RestClientException ex) {
//
//        ErrorResponse error = new ErrorResponse(
//                HttpStatus.SERVICE_UNAVAILABLE.value(),
//                "Authentication service is temporarily unavailable"
//        );
//
//        return ResponseEntity
//                .status(HttpStatus.SERVICE_UNAVAILABLE)
//                .body(error);
//    }
}