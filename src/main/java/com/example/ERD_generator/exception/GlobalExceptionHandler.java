package com.example.ERD_generator.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

//@RestControllerAdvice
//public class GlobalExceptionHandler {

    /**
     * 비즈니스 로직 수행 중 발생한 커스텀 예외를 처리합니다.
     * (EntityNotFoundException, InvalidValueException 등 포함)
     */
//    @ExceptionHandler(BusinessException.class)
//    protected ResponseEntity<ErrorResponse> handleBusinessException(BusinessException e) {
//        // 상세 정보(detail)가 있다면 로그에 함께 남겨 디버깅을 돕습니다.
//        log.error("BusinessException: {} | Detail: {}", e.getErrorCode().getMessage(), e.getDetail());
//
//        ErrorCode errorCode = e.getErrorCode();
//        // ErrorResponse 객체를 생성하여 클라이언트에게 통일된 규격으로 응답합니다.
//        ErrorResponse response = ErrorResponse.of(errorCode, e.getDetail());
//
//        return new ResponseEntity<>(response, errorCode.getStatus());
//    }

    /**
     * 그 외 예상치 못한 모든 시스템 예외를 처리합니다.
     */
//    @ExceptionHandler(Exception.class)
//    protected ResponseEntity<ErrorResponse> handleException(Exception e) {
//        log.error("Unhandled Exception: ", e);
//
//        // 내부 서버 오류용 공통 에러 코드를 사용합니다.
//        ErrorResponse response = ErrorResponse.of(ErrorCode.INTERNAL_SERVER_ERROR);
//        return new ResponseEntity<>(response, ErrorCode.INTERNAL_SERVER_ERROR.getStatus());
//    }

//}
