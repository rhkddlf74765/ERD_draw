package com.example.ERD_generator.exception;

import java.text.ParseException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    protected ResponseEntity<ErrorResponse> handleBusinessException(BusinessException e) {
        log.warn("BusinessException: {} | Detail: {}", e.getErrorCode().getMessage(), e.getDetail());

        ErrorCode errorCode = e.getErrorCode();
        ErrorResponse response = ErrorResponse.of(errorCode, e.getDetail());
        return new ResponseEntity<>(response, errorCode.getStatus());
    }

    @ExceptionHandler({IllegalArgumentException.class, ParseException.class})
    protected ResponseEntity<SimpleMessageResponse> handleBadRequest(Exception e) {
        log.warn("BadRequest: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new SimpleMessageResponse(e.getMessage()));
    }

    public record SimpleMessageResponse(String message) {
    }
}
