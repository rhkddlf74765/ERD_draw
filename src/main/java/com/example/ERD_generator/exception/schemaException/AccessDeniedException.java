package com.example.ERD_generator.exception.schemaException;

import com.example.ERD_generator.exception.BusinessException;
import com.example.ERD_generator.exception.ErrorCode;

public class AccessDeniedException extends BusinessException {
    public AccessDeniedException(ErrorCode errorCode) {
        super(errorCode);
    }
//    public AccessDeniedException(ErrorCode errorCode, String detail) {
////        super(errorCode, detail);
//    }
}
