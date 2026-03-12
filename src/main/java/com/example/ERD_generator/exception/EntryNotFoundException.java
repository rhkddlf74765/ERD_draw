package com.example.ERD_generator.exception;

public class EntryNotFoundException extends BusinessException {

    public EntryNotFoundException(ErrorCode errorCode) {
        super(errorCode);
    }

//    public EntryNotFoundException(String message, ErrorCode errorCode) {
//        super(String.format("값 [%s]이(가) 유효하지 않음. (원인: %s)", value, errorCode.getMessage()), errorCode);
//    }
}
