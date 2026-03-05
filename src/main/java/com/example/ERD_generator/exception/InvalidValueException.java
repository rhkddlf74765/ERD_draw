package com.example.ERD_generator.exception;

public class InvalidValueException extends BusinessException {

    public InvalidValueException(ErrorCode errorCode) {
        super(errorCode);
    }

    // 특정 값과 함께 에러를 던질 때 사용하는 생성자
    public InvalidValueException(String value, ErrorCode errorCode) {
        super(String.format("값 [%s]이(가) 유효하지 않음. (원인: %s)", value, errorCode.getMessage()), errorCode);
    }
}

