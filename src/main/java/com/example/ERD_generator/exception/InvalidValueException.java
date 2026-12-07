package com.example.ERD_generator.exception;

public class InvalidValueException extends BusinessException {

    /**
     * 오류 코드의 기본 메시지로 예외를 만든다.
     *
     * @param errorCode 오류 코드
     */
    public InvalidValueException(ErrorCode errorCode) {
        super(errorCode);
    }

    /**
     * 문제가 된 값을 메시지에 담아 예외를 만든다.
     *
     * @param value     유효하지 않은 값
     * @param errorCode 오류 코드. 메시지 끝에 원인으로 붙는다
     */
    public InvalidValueException(String value, ErrorCode errorCode) {
        super(String.format("Invalid value [%s]. (cause: %s)", value, errorCode.getMessage()), errorCode);
    }
}

